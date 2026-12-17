package jcat.solver;

import com.microsoft.z3.*;
import jcat.domain.SolverContract;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Owns native context; BOOL and Java 32/64-bit integral carriers. */
public final class Z3Solver implements SolverContract {
    private static Path loaded;
    private final Context context;
    private final Object operation=new Object(),lifecycle=new Object();
    private volatile boolean closed;
    private boolean disposed;
    private volatile boolean cancelled;
    private volatile String smt="NOT_RUN", modelText="NOT_RUN";
    public Z3Solver(Path nativeDirectory) throws IOException {
        load(nativeDirectory);
        context=new Context(Map.of("model","true"));
    }
    private static synchronized void load(Path directory) throws IOException {
        Path real=directory.toRealPath();
        if(loaded!=null) {
            if(!loaded.equals(real)) throw new IllegalArgumentException("Different native bundle in same JVM");
            return;
        }
        String extension=System.getProperty("os.name").contains("Mac")?".dylib":".so";
        System.load(real.resolve("libz3"+extension).toString());
        System.load(real.resolve("libz3java"+extension).toString());
        loaded=real;
    }
    public String constraintsEvidence() {return smt;}
    public String modelEvidence() {return modelText;}
    public void cancel() {
        interrupt(false);
        // Never dispose while encoding/check/model extraction owns native state.
        synchronized(operation) {dispose();}
    }
    private void interrupt(boolean close) {
        synchronized(lifecycle) {
            if(close)closed=true;
            cancelled=true;
            if(!disposed)context.interrupt();
        }
    }
    private void dispose() {
        synchronized(lifecycle) {if(!disposed){context.close();disposed=true;}}
    }
    @Override public Result solve(List<Term> constraints, long timeoutMillis) {
        synchronized(operation) {return solveActive(constraints,timeoutMillis);}
    }
    private Result cancelledResult() {
        modelText="UNKNOWN";
        return new Result(SolverContract.Status.UNKNOWN,Map.of(),"CANCELLED");
    }
    private Result solveActive(List<Term> constraints, long timeoutMillis) {
        smt="NOT_RUN"; modelText="NOT_RUN";
        if(closed) return new Result(SolverContract.Status.ERROR,Map.of(),"SOLVER_CLOSED");
        if(cancelled || Thread.currentThread().isInterrupted()) return cancelledResult();
        if(timeoutMillis<=0 || timeoutMillis>Integer.MAX_VALUE) return new Result(SolverContract.Status.ERROR,Map.of(),"INVALID_TIMEOUT");
        Map<String,Expr<?>> vars=new TreeMap<>();
        Map<String,Sort> sorts=new TreeMap<>();
        Map<Term,Expr<?>> encoded=new IdentityHashMap<>();
        try {
            long encodeStart=System.nanoTime();
            Solver solver=context.mkSolver();
            Params params=context.mkParams(); params.add("timeout",(int)timeoutMillis); params.add("random_seed",0); solver.setParameters(params);
            for(Term constraint:constraints) {
                if(cancelled || Thread.currentThread().isInterrupted())return cancelledResult();
                if(constraint.sort!=Sort.BOOL) throw new IllegalArgumentException("NON_BOOLEAN_CONSTRAINT");
                solver.add((BoolExpr)encode(constraint,vars,sorts,encoded));
            }
            smt=solver.toString();
            if(smt.isBlank()) smt="; empty path condition = true\n(assert true)\n";
            jcat.reporting.PhaseMetrics.add("encoding",encodeStart);
            long solveStart=System.nanoTime();
            com.microsoft.z3.Status status=solver.check();
            jcat.reporting.PhaseMetrics.add("solve",solveStart);
            if(cancelled || Thread.currentThread().isInterrupted())return cancelledResult();
            if(status==com.microsoft.z3.Status.UNSATISFIABLE) {modelText="UNSAT";return new Result(SolverContract.Status.UNSAT,Map.of(),"");}
            if(status==com.microsoft.z3.Status.UNKNOWN) {modelText="UNKNOWN";return new Result(SolverContract.Status.UNKNOWN,Map.of(),solver.getReasonUnknown());}
            long decodeStart=System.nanoTime();
            Model model=solver.getModel(); modelText=model.toString();
            if(modelText.isBlank()) modelText="; empty model\n";
            Map<String,ModelValue> values=new TreeMap<>();
            for(String id:vars.keySet()) {
                Expr<?> value=model.evaluate(vars.get(id),true);
                Sort sort=sorts.get(id);
                if(sort==Sort.STRING_SEQ) {
                    @SuppressWarnings("unchecked") SeqExpr<BitVecSort> sequence=(SeqExpr<BitVecSort>)vars.get(id);
                    Expr<?> size=model.eval(context.mkLength(sequence),true);
                    if(!(size instanceof IntNum))throw new IllegalArgumentException("STRING_MODEL_LENGTH_NOT_INT");
                    int length=((IntNum)size).getInt();
                    if(length<0 || length>16)throw new IllegalArgumentException("STRING_MODEL_LENGTH_BOUND");
                    StringBuilder units=new StringBuilder();
                    for(int i=0;i<length;i++) {
                        Expr<?> unit=model.eval(context.mkNth(sequence,context.mkInt(i)),true);
                        if(!(unit instanceof BitVecNum) || ((BitVecNum)unit).getBigInteger().bitLength()>16)
                            throw new IllegalArgumentException("STRING_MODEL_UNIT_NOT_BV16");
                        units.append((char)((BitVecNum)unit).getInt());
                    }
                    values.put(id,new ModelValue(units.toString()));continue;
                }
                long bits=sort==Sort.BOOL?(value.isTrue()?1:0):sort==Sort.INT64?((BitVecNum)value).getBigInteger().longValue():((BitVecNum)value).getBigInteger().intValue();
                values.put(id,new ModelValue(sort,bits));
            }
            jcat.reporting.PhaseMetrics.add("modelDecode",decodeStart);
            return cancelled || Thread.currentThread().isInterrupted()?cancelledResult():new Result(SolverContract.Status.SAT,values,"");
        } catch(Z3Exception|IllegalArgumentException|ClassCastException error) {
            modelText="ERROR: "+error.getMessage();
            return new Result(SolverContract.Status.ERROR,Map.of(),error.toString());
        }
    }
    // Terms are immutable. Keep native AST sharing within this query/context;
    // never retain models, outcomes, traces or variable registries across solves.
    private Expr<?> encode(Term term,Map<String,Expr<?>> vars,Map<String,Sort> sorts,Map<Term,Expr<?>> encoded) {
        Expr<?> cached=encoded.get(term);
        if(cached!=null)return cached;
        Expr<?> value=encodeUncached(term,vars,sorts,encoded);
        encoded.put(term,value);
        return value;
    }
    private Expr<?> encodeUncached(Term term,Map<String,Expr<?>> vars,Map<String,Sort> sorts,Map<Term,Expr<?>> encoded) {
        if(term.operator.startsWith("seq-literal:")) {
            if(term.sort!=Sort.STRING_SEQ || !term.operands.isEmpty())throw new IllegalArgumentException("SEQ_LITERAL_SORT");
            String hex=term.operator.substring(12);
            if(hex.length()%4!=0 || hex.length()>64)throw new IllegalArgumentException("SEQ_LITERAL_UNITS");
            @SuppressWarnings("unchecked") SeqExpr<BitVecSort> sequence=(SeqExpr<BitVecSort>)(SeqExpr<?>)
                context.mkEmptySeq(context.mkSeqSort(context.mkBitVecSort(16)));
            for(int i=0;i<hex.length();i+=4)sequence=context.mkConcat(sequence,
                context.mkUnit(context.mkBV(Integer.parseInt(hex.substring(i,i+4),16),16)));
            return sequence;
        }
        if(term.operator.equals("seq-char") || term.operator.equals("seq-int32")) {
            if(term.sort!=Sort.STRING_SEQ || term.operands.size()!=1 || term.operands.get(0).sort!=Sort.INT32)
                throw new IllegalArgumentException("SEQ_CONVERSION_SORT");
            BitVecExpr value=(BitVecExpr)encode(term.operands.get(0),vars,sorts,encoded);
            if(term.operator.equals("seq-char"))return context.mkUnit(context.mkExtract(15,0,value));
            // Signed BV32 -> mathematical Int avoids overflow when negating MIN_VALUE.
            IntExpr signed=context.mkBV2Int(value,true);
            BoolExpr negative=context.mkLt(signed,context.mkInt(0));
            IntExpr magnitude=(IntExpr)context.mkITE(negative,context.mkUnaryMinus(signed),signed);
            @SuppressWarnings("unchecked") SeqExpr<BitVecSort> empty=(SeqExpr<BitVecSort>)(SeqExpr<?>)
                context.mkEmptySeq(context.mkSeqSort(context.mkBitVecSort(16)));
            @SuppressWarnings("unchecked") SeqExpr<BitVecSort> sequence=(SeqExpr<BitVecSort>)context.mkITE(negative,
                context.mkUnit(context.mkBV(45,16)),empty);
            for(long power=1_000_000_000L;power>=1;power/=10) {
                IntExpr digit=context.mkMod((IntExpr)context.mkDiv(magnitude,context.mkInt(power)),context.mkInt(10));
                SeqExpr<BitVecSort> unit=context.mkUnit(context.mkInt2BV(16,context.mkAdd(context.mkInt(48),digit)));
                @SuppressWarnings("unchecked") SeqExpr<BitVecSort> part=power==1?unit:(SeqExpr<BitVecSort>)
                    context.mkITE(context.mkGe(magnitude,context.mkInt(power)),unit,empty);
                sequence=context.mkConcat(sequence,part);
            }
            return sequence;
        }
        if(term.operator.startsWith("seq-") && !term.operator.startsWith("seq-literal:")) {
            String op=term.operator;
            boolean predicate=op.equals("seq-contains") || op.equals("seq-prefix") || op.equals("seq-suffix");
            boolean index=op.equals("seq-index");
            boolean binarySequence=predicate || index || op.equals("seq-concat");
            if((op.equals("seq-length") && (term.sort!=Sort.INT32 || term.operands.size()!=1)) ||
                (op.equals("seq-bound16") && (term.sort!=Sort.BOOL || term.operands.size()!=1)) ||
                (op.equals("seq-nth") && (term.sort!=Sort.INT32 || term.operands.size()!=2 || term.operands.get(1).sort!=Sort.INT32)) ||
                (op.equals("seq-extract") && (term.sort!=Sort.STRING_SEQ || term.operands.size()!=3 ||
                    term.operands.get(1).sort!=Sort.INT32 || term.operands.get(2).sort!=Sort.INT32)) ||
                (op.equals("seq-concat") && (term.sort!=Sort.STRING_SEQ || term.operands.size()!=2)) ||
                (predicate && (term.sort!=Sort.BOOL || term.operands.size()!=2)) ||
                (index && (term.sort!=Sort.INT32 || term.operands.size()!=3 || term.operands.get(2).sort!=Sort.INT32)))
                throw new IllegalArgumentException("SEQ_TERM_SORT");
            if(!op.equals("seq-length") && !op.equals("seq-bound16") && !op.equals("seq-nth") && !op.equals("seq-extract") && !binarySequence)
                throw new IllegalArgumentException("UNSUPPORTED_SEQ_OPERATOR");
            if(term.operands.get(0).sort!=Sort.STRING_SEQ ||
                (binarySequence && term.operands.get(1).sort!=Sort.STRING_SEQ))
                throw new IllegalArgumentException("SEQ_RECEIVER_SORT");
            @SuppressWarnings("unchecked") SeqExpr<BitVecSort> sequence=(SeqExpr<BitVecSort>)encode(term.operands.get(0),vars,sorts,encoded);
            if(op.equals("seq-length"))return context.mkInt2BV(32,context.mkLength(sequence));
            if(op.equals("seq-bound16"))return context.mkLe(context.mkLength(sequence),context.mkInt(16));
            if(binarySequence) {
                @SuppressWarnings("unchecked") SeqExpr<BitVecSort> other=(SeqExpr<BitVecSort>)encode(term.operands.get(1),vars,sorts,encoded);
                switch(op) {
                    case "seq-contains": return context.mkContains(sequence,other);
                    case "seq-prefix": return context.mkPrefixOf(other,sequence);
                    case "seq-suffix": return context.mkSuffixOf(other,sequence);
                    case "seq-index":
                        IntExpr from=context.mkBV2Int((BitVecExpr)encode(term.operands.get(2),vars,sorts,encoded),true);
                        return context.mkInt2BV(32,context.mkIndexOf(sequence,other,from));
                    default: return context.mkConcat(sequence,other);
                }
            }
            ArithExpr<IntSort> begin=context.mkBV2Int((BitVecExpr)encode(term.operands.get(1),vars,sorts,encoded),true);
            if(op.equals("seq-nth"))return context.mkZeroExt(16,(BitVecExpr)context.mkNth(sequence,begin));
            ArithExpr<IntSort> count=context.mkBV2Int((BitVecExpr)encode(term.operands.get(2),vars,sorts,encoded),true);
            return context.mkExtract(sequence,begin,count);
        }
        if(term.operator.equals("array-zero")) {
            Sort elementSort=term.sort.arrayElementSort();
            if(elementSort==null || !term.operands.isEmpty())throw new IllegalArgumentException("ARRAY_ZERO_SORT");
            Expr<?> zero=elementSort==Sort.BOOL?context.mkFalse():context.mkBV(0,elementSort==Sort.INT64?64:32);
            return context.mkConstArray(context.mkBitVecSort(32),zero);
        }
        if(term.operator.equals("array-store") || term.operator.equals("array-select")) {
            boolean store=term.operator.equals("array-store");
            if(term.operands.size()!=(store?3:2))throw new IllegalArgumentException("ARRAY_TERM_ARITY");
            Sort arraySort=term.operands.get(0).sort;
            Sort elementSort=arraySort.arrayElementSort();
            if(elementSort==null || term.operands.get(1).sort!=Sort.INT32 ||
                    (store && (term.sort!=arraySort || term.operands.get(2).sort!=elementSort)) ||
                    (!store && term.sort!=elementSort))throw new IllegalArgumentException("ARRAY_TERM_SORT");
            @SuppressWarnings("unchecked") Expr<ArraySort<BitVecSort,com.microsoft.z3.Sort>> array=
                (Expr<ArraySort<BitVecSort,com.microsoft.z3.Sort>>)encode(term.operands.get(0),vars,sorts,encoded);
            BitVecExpr index=(BitVecExpr)encode(term.operands.get(1),vars,sorts,encoded);
            if(!store)return context.mkSelect(array,index);
            @SuppressWarnings("unchecked") Expr<com.microsoft.z3.Sort> value=
                (Expr<com.microsoft.z3.Sort>)encode(term.operands.get(2),vars,sorts,encoded);
            return context.mkStore(array,index,value);
        }
        if(term.operator.equals("array-ite")) {
            if(term.sort.arrayElementSort()==null || term.operands.size()!=3 || term.operands.get(0).sort!=Sort.BOOL ||
                    term.operands.get(1).sort!=term.sort || term.operands.get(2).sort!=term.sort)
                throw new IllegalArgumentException("ARRAY_ITE_SORT");
            return context.mkITE((BoolExpr)encode(term.operands.get(0),vars,sorts,encoded),
                encode(term.operands.get(1),vars,sorts,encoded),encode(term.operands.get(2),vars,sorts,encoded));
        }
        if(term.sort!=Sort.BOOL && term.sort!=Sort.INT32 && term.sort!=Sort.INT64 && term.sort!=Sort.CHAR16 && term.sort!=Sort.STRING_SEQ) throw new IllegalArgumentException("UNSUPPORTED_SORT");
        int width=term.sort==Sort.INT64?64:term.sort==Sort.CHAR16?16:32;
        if(term.operator.equals("box-char16") || term.operator.equals("unbox-char16")) {
            boolean pack=term.operator.equals("box-char16");
            if(term.operands.size()!=1 || term.sort!=(pack?Sort.CHAR16:Sort.INT32) || term.operands.get(0).sort!=(pack?Sort.INT32:Sort.CHAR16))throw new IllegalArgumentException("BOX_CHAR_SORT");
            BitVecExpr payload=(BitVecExpr)encode(term.operands.get(0),vars,sorts,encoded);
            return pack?context.mkExtract(15,0,payload):context.mkZeroExt(16,payload);
        }
        if(term.operator.startsWith("exact:")) {
            if(term.sort!=Sort.BOOL || term.operands.size()!=2 || term.operands.get(0).sort!=term.operands.get(1).sort ||
                    !Set.of(Sort.INT32,Sort.INT64).contains(term.operands.get(0).sort))throw new IllegalArgumentException("EXACT_TERM_SORT");
            BitVecExpr a=(BitVecExpr)encode(term.operands.get(0),vars,sorts,encoded),b=(BitVecExpr)encode(term.operands.get(1),vars,sorts,encoded);
            int bits=a.getSortSize();BitVecExpr x=context.mkSignExt(bits,a),y=context.mkSignExt(bits,b),wide;
            switch(term.operator) {
                case "exact:+":wide=context.mkBVAdd(x,y);break;case "exact:-":wide=context.mkBVSub(x,y);break;
                case "exact:*":wide=context.mkBVMul(x,y);break;default:throw new IllegalArgumentException("UNSUPPORTED_EXACT_OPERATOR");
            }
            BoolExpr fits=context.mkEq(wide,context.mkSignExt(bits,context.mkExtract(bits-1,0,wide)));
            // x*0 always fits. This redundant disjunction keeps the signed
            // double-width definition while giving SAT a cheap normal witness.
            // It changes neither the overflow predicate nor the query budget.
            return term.operator.equals("exact:*")?context.mkOr(context.mkEq(a,context.mkBV(0,bits)),
                context.mkEq(b,context.mkBV(0,bits)),fits):fits;
        }
        if(term.operator.startsWith("const:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("LITERAL_ARITY");
            long value=Long.parseLong(term.operator.substring(6));
            if(term.sort==Sort.CHAR16 && (value<0 || value>65535))throw new IllegalArgumentException("CHAR16_LITERAL_RANGE");
            if(term.sort==Sort.INT32 && value!=(int)value)throw new IllegalArgumentException("INT32_LITERAL_RANGE");
            if(term.sort==Sort.BOOL && value!=0 && value!=1) throw new IllegalArgumentException("BOOLEAN_VALUE");
            return term.sort==Sort.BOOL?context.mkBool(value!=0):context.mkBV(value,width);
        }
        if(term.operator.startsWith("var:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("VARIABLE_ARITY");
            String id=term.operator.substring(4);
            if(sorts.containsKey(id)&&sorts.get(id)!=term.sort) throw new IllegalArgumentException("VARIABLE_SORT_CONFLICT");
            sorts.put(id,term.sort);
            return vars.computeIfAbsent(id,key -> term.sort==Sort.BOOL?context.mkBoolConst(key):
                term.sort==Sort.STRING_SEQ?context.mkConst(key,context.mkSeqSort(context.mkBitVecSort(16))):context.mkBVConst(key,width));
        }
        List<Expr<?>> args=new ArrayList<>();
        for(Term operand:term.operands) args.add(encode(operand,vars,sorts,encoded));
        String op=term.operator;
        if(op.equals("ite")) {
            if(args.size()!=3 || !(args.get(0) instanceof BoolExpr))throw new IllegalArgumentException("ITE_ARITY_OR_CONDITION");
            if(!args.get(1).getSort().equals(args.get(2).getSort()))throw new IllegalArgumentException("ITE_BRANCH_SORT");
            Expr<?> result=context.mkITE((BoolExpr)args.get(0),args.get(1),args.get(2));
            if((term.sort==Sort.BOOL)!=result.isBool() || result instanceof BitVecExpr && ((BitVecExpr)result).getSortSize()!=width ||
                    term.sort==Sort.STRING_SEQ && !(result instanceof SeqExpr))
                throw new IllegalArgumentException("ITE_RESULT_SORT");
            return result;
        }
        int arity=op.equals("!")||op.equals("neg")||op.equals("~")||op.startsWith("cast:")?1:2;
        if(args.size()!=arity) throw new IllegalArgumentException("OPERATOR_ARITY");
        Expr<?> a=args.get(0), b=arity==2?args.get(1):null;
        if(Set.of("<<",">>",">>>").contains(op)) {
            if(!(a instanceof BitVecExpr) || !(b instanceof BitVecExpr))throw new IllegalArgumentException("SHIFT_SORT");
            int leftWidth=((BitVecExpr)a).getSortSize(),rightWidth=((BitVecExpr)b).getSortSize();
            if(rightWidth<leftWidth)b=context.mkSignExt(leftWidth-rightWidth,(BitVecExpr)b);
            if(rightWidth>leftWidth)b=context.mkExtract(leftWidth-1,0,(BitVecExpr)b);
            b=context.mkBVAND((BitVecExpr)b,context.mkBV(leftWidth-1,leftWidth));
        }
        Expr<?> result;
        switch(op) {
            case "cast:int": case "cast:byte": case "cast:short": case "cast:char": case "cast:long":
                if(term.sort!=(op.equals("cast:long")?Sort.INT64:Sort.INT32) || !(a instanceof BitVecExpr)) throw new IllegalArgumentException("INVALID_CAST_SORT");
                BitVecExpr input=(BitVecExpr)a;
                result=op.equals("cast:long")?(input.getSortSize()==64?input:context.mkSignExt(32,input)):
                        op.equals("cast:int")?(input.getSortSize()==32?input:context.mkExtract(31,0,input)):
                        op.equals("cast:byte")?context.mkSignExt(24,context.mkExtract(7,0,input)):
                        op.equals("cast:short")?context.mkSignExt(16,context.mkExtract(15,0,input)):
                        context.mkZeroExt(16,context.mkExtract(15,0,input));
                break;
            case "!": result=context.mkNot((BoolExpr)a); break;
            case "neg": result=context.mkBVNeg((BitVecExpr)a); break;
            case "~": result=context.mkBVNot((BitVecExpr)a); break;
            case "==": result=context.mkEq(a,b); break;
            case "!=": result=context.mkNot(context.mkEq(a,b)); break;
            case "+": result=context.mkBVAdd((BitVecExpr)a,(BitVecExpr)b); break;
            case "-": result=context.mkBVSub((BitVecExpr)a,(BitVecExpr)b); break;
            case "*": result=context.mkBVMul((BitVecExpr)a,(BitVecExpr)b); break;
            case "/": result=context.mkBVSDiv((BitVecExpr)a,(BitVecExpr)b); break;
            case "%": result=context.mkBVSRem((BitVecExpr)a,(BitVecExpr)b); break;
            case "<": result=context.mkBVSLT((BitVecExpr)a,(BitVecExpr)b); break;
            case "<=": result=context.mkBVSLE((BitVecExpr)a,(BitVecExpr)b); break;
            case ">": result=context.mkBVSGT((BitVecExpr)a,(BitVecExpr)b); break;
            case ">=": result=context.mkBVSGE((BitVecExpr)a,(BitVecExpr)b); break;
            case "&": result=a.isBool()?context.mkAnd((BoolExpr)a,(BoolExpr)b):context.mkBVAND((BitVecExpr)a,(BitVecExpr)b); break;
            case "|": result=a.isBool()?context.mkOr((BoolExpr)a,(BoolExpr)b):context.mkBVOR((BitVecExpr)a,(BitVecExpr)b); break;
            case "^": result=a.isBool()?context.mkXor((BoolExpr)a,(BoolExpr)b):context.mkBVXOR((BitVecExpr)a,(BitVecExpr)b); break;
            case "<<": result=context.mkBVSHL((BitVecExpr)a,(BitVecExpr)b); break;
            case ">>": result=context.mkBVASHR((BitVecExpr)a,(BitVecExpr)b); break;
            case ">>>": result=context.mkBVLSHR((BitVecExpr)a,(BitVecExpr)b); break;
            default: throw new IllegalArgumentException("UNSUPPORTED_OPERATOR: "+op);
        }
        if((term.sort==Sort.BOOL)!=result.isBool()) throw new IllegalArgumentException("RESULT_SORT_MISMATCH");
        if(result instanceof BitVecExpr && ((BitVecExpr)result).getSortSize()!=width)throw new IllegalArgumentException("RESULT_WIDTH_MISMATCH");
        return result;
    }
    @Override public void close() {
        interrupt(true);
        synchronized(operation) {dispose();}
    }
}
