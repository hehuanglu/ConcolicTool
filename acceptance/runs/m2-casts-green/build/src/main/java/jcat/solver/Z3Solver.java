package jcat.solver;

import com.microsoft.z3.*;
import jcat.domain.SolverContract;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Owns native context; encodes only BOOL/INT32 with Java signed operators. */
public final class Z3Solver implements SolverContract {
    private static Path loaded;
    private final Context context;
    private boolean closed;
    private volatile boolean cancelled;
    private String smt="NOT_RUN", modelText="NOT_RUN";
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
    public void cancel() {cancelled=true; if(!closed) context.interrupt();}
    @Override public Result solve(List<Term> constraints, long timeoutMillis) {
        smt="NOT_RUN"; modelText="NOT_RUN";
        if(closed) return new Result(SolverContract.Status.ERROR,Map.of(),"SOLVER_CLOSED");
        if(cancelled || Thread.currentThread().isInterrupted()) return new Result(SolverContract.Status.UNKNOWN,Map.of(),"CANCELLED");
        if(timeoutMillis<=0 || timeoutMillis>Integer.MAX_VALUE) return new Result(SolverContract.Status.ERROR,Map.of(),"INVALID_TIMEOUT");
        Map<String,Expr<?>> vars=new TreeMap<>();
        Map<String,Sort> sorts=new TreeMap<>();
        try {
            Solver solver=context.mkSolver();
            Params params=context.mkParams(); params.add("timeout",(int)timeoutMillis); params.add("random_seed",0); solver.setParameters(params);
            for(Term constraint:constraints) {
                if(constraint.sort!=Sort.BOOL) throw new IllegalArgumentException("NON_BOOLEAN_CONSTRAINT");
                solver.add((BoolExpr)encode(constraint,vars,sorts));
            }
            smt=solver.toString();
            if(smt.isBlank()) smt="; empty path condition = true\n(assert true)\n";
            com.microsoft.z3.Status status=solver.check();
            if(status==com.microsoft.z3.Status.UNSATISFIABLE) {modelText="UNSAT";return new Result(SolverContract.Status.UNSAT,Map.of(),"");}
            if(status==com.microsoft.z3.Status.UNKNOWN) {modelText="UNKNOWN";return new Result(SolverContract.Status.UNKNOWN,Map.of(),solver.getReasonUnknown());}
            Model model=solver.getModel(); modelText=model.toString();
            if(modelText.isBlank()) modelText="; empty model\n";
            Map<String,ModelValue> values=new TreeMap<>();
            for(String id:vars.keySet()) {
                Expr<?> value=model.evaluate(vars.get(id),true);
                Sort sort=sorts.get(id);
                long bits=sort==Sort.BOOL?(value.isTrue()?1:0):((BitVecNum)value).getBigInteger().intValue();
                values.put(id,new ModelValue(sort,bits));
            }
            return new Result(SolverContract.Status.SAT,values,"");
        } catch(Z3Exception|IllegalArgumentException|ClassCastException error) {
            modelText="ERROR: "+error.getMessage();
            return new Result(SolverContract.Status.ERROR,Map.of(),error.toString());
        }
    }
    private Expr<?> encode(Term term,Map<String,Expr<?>> vars,Map<String,Sort> sorts) {
        if(term.sort!=Sort.BOOL && term.sort!=Sort.INT32) throw new IllegalArgumentException("UNSUPPORTED_SORT");
        if(term.operator.startsWith("const:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("LITERAL_ARITY");
            int value=Integer.parseInt(term.operator.substring(6));
            if(term.sort==Sort.BOOL && value!=0 && value!=1) throw new IllegalArgumentException("BOOLEAN_VALUE");
            return term.sort==Sort.BOOL?context.mkBool(value!=0):context.mkBV(value,32);
        }
        if(term.operator.startsWith("var:")) {
            if(!term.operands.isEmpty()) throw new IllegalArgumentException("VARIABLE_ARITY");
            String id=term.operator.substring(4);
            if(sorts.containsKey(id)&&sorts.get(id)!=term.sort) throw new IllegalArgumentException("VARIABLE_SORT_CONFLICT");
            sorts.put(id,term.sort);
            return vars.computeIfAbsent(id,key -> term.sort==Sort.BOOL?context.mkBoolConst(key):context.mkBVConst(key,32));
        }
        List<Expr<?>> args=new ArrayList<>();
        for(Term operand:term.operands) args.add(encode(operand,vars,sorts));
        String op=term.operator;
        int arity=op.equals("!")||op.equals("neg")||op.equals("~")||op.startsWith("cast:")?1:2;
        if(args.size()!=arity) throw new IllegalArgumentException("OPERATOR_ARITY");
        Expr<?> a=args.get(0), b=arity==2?args.get(1):null;
        Expr<?> result;
        switch(op) {
            case "cast:int": case "cast:byte": case "cast:short": case "cast:char":
                if(term.sort!=Sort.INT32 || term.operands.get(0).sort!=Sort.INT32) throw new IllegalArgumentException("INVALID_CAST_SORT");
                BitVecExpr input=(BitVecExpr)a;
                result=op.equals("cast:int")?input:op.equals("cast:byte")?context.mkSignExt(24,context.mkExtract(7,0,input)):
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
            case "<<": result=context.mkBVSHL((BitVecExpr)a,context.mkBVAND((BitVecExpr)b,context.mkBV(31,32))); break;
            case ">>": result=context.mkBVASHR((BitVecExpr)a,context.mkBVAND((BitVecExpr)b,context.mkBV(31,32))); break;
            case ">>>": result=context.mkBVLSHR((BitVecExpr)a,context.mkBVAND((BitVecExpr)b,context.mkBV(31,32))); break;
            default: throw new IllegalArgumentException("UNSUPPORTED_OPERATOR: "+op);
        }
        if((term.sort==Sort.BOOL)!=result.isBool()) throw new IllegalArgumentException("RESULT_SORT_MISMATCH");
        return result;
    }
    @Override public void close() {if(!closed){closed=true;context.close();}}
}
