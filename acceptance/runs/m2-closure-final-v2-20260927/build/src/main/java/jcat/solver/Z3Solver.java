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
        try {
            Solver solver=context.mkSolver();
            Params params=context.mkParams(); params.add("timeout",(int)timeoutMillis); params.add("random_seed",0); solver.setParameters(params);
            for(Term constraint:constraints) {
                if(cancelled || Thread.currentThread().isInterrupted())return cancelledResult();
                if(constraint.sort!=Sort.BOOL) throw new IllegalArgumentException("NON_BOOLEAN_CONSTRAINT");
                solver.add((BoolExpr)encode(constraint,vars,sorts));
            }
            smt=solver.toString();
            if(smt.isBlank()) smt="; empty path condition = true\n(assert true)\n";
            com.microsoft.z3.Status status=solver.check();
            if(cancelled || Thread.currentThread().isInterrupted())return cancelledResult();
            if(status==com.microsoft.z3.Status.UNSATISFIABLE) {modelText="UNSAT";return new Result(SolverContract.Status.UNSAT,Map.of(),"");}
            if(status==com.microsoft.z3.Status.UNKNOWN) {modelText="UNKNOWN";return new Result(SolverContract.Status.UNKNOWN,Map.of(),solver.getReasonUnknown());}
            Model model=solver.getModel(); modelText=model.toString();
            if(modelText.isBlank()) modelText="; empty model\n";
            Map<String,ModelValue> values=new TreeMap<>();
            for(String id:vars.keySet()) {
                Expr<?> value=model.evaluate(vars.get(id),true);
                Sort sort=sorts.get(id);
                long bits=sort==Sort.BOOL?(value.isTrue()?1:0):sort==Sort.INT64?((BitVecNum)value).getBigInteger().longValue():((BitVecNum)value).getBigInteger().intValue();
                values.put(id,new ModelValue(sort,bits));
            }
            return cancelled || Thread.currentThread().isInterrupted()?cancelledResult():new Result(SolverContract.Status.SAT,values,"");
        } catch(Z3Exception|IllegalArgumentException|ClassCastException error) {
            modelText="ERROR: "+error.getMessage();
            return new Result(SolverContract.Status.ERROR,Map.of(),error.toString());
        }
    }
    private Expr<?> encode(Term term,Map<String,Expr<?>> vars,Map<String,Sort> sorts) {
        if(term.sort!=Sort.BOOL && term.sort!=Sort.INT32 && term.sort!=Sort.INT64) throw new IllegalArgumentException("UNSUPPORTED_SORT");
        int width=term.sort==Sort.INT64?64:32;
        if(term.operator.startsWith("const:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("LITERAL_ARITY");
            long value=Long.parseLong(term.operator.substring(6));
            if(term.sort==Sort.INT32 && value!=(int)value)throw new IllegalArgumentException("INT32_LITERAL_RANGE");
            if(term.sort==Sort.BOOL && value!=0 && value!=1) throw new IllegalArgumentException("BOOLEAN_VALUE");
            return term.sort==Sort.BOOL?context.mkBool(value!=0):context.mkBV(value,width);
        }
        if(term.operator.startsWith("var:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("VARIABLE_ARITY");
            String id=term.operator.substring(4);
            if(sorts.containsKey(id)&&sorts.get(id)!=term.sort) throw new IllegalArgumentException("VARIABLE_SORT_CONFLICT");
            sorts.put(id,term.sort);
            return vars.computeIfAbsent(id,key -> term.sort==Sort.BOOL?context.mkBoolConst(key):context.mkBVConst(key,width));
        }
        List<Expr<?>> args=new ArrayList<>();
        for(Term operand:term.operands) args.add(encode(operand,vars,sorts));
        String op=term.operator;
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
