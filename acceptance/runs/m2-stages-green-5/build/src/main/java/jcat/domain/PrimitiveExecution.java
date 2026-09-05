package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.Semantics.SourceRef;
import jcat.domain.SolverContract.*;
import java.util.*;

/** Concrete + symbolic evaluation of one path over persistent local state. */
public final class PrimitiveExecution {
    public static final class Value {
        public final Sort sort; public final long bits; public final Term term;
        public Value(Sort sort,long bits,Term term) {this.sort=sort;this.bits=JavaPrimitive.carrier(sort).convert(bits);this.term=term;}
    }
    public static final class Decision {
        public final String nodeId; public final Term condition; public final boolean taken;
        Decision(String nodeId,Term condition,boolean taken) {this.nodeId=nodeId;this.condition=condition;this.taken=taken;}
        public Term constraint() {return taken?condition:Terms.not(condition);}
        @Override public String toString() {return nodeId+"="+taken+":"+condition;}
    }
    public static final class Outcome {
        public final Value value; public final String exception;
        public final List<Decision> decisions; public final List<String> visited;
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited) {
            this.value=value;this.exception=exception;this.decisions=List.copyOf(decisions);this.visited=List.copyOf(visited);
        }
    }
    private static final class State {
        final Map<String,Value> locals;
        State(Map<String,Value> locals) {this.locals=Map.copyOf(locals);}
        State put(String id,Value value) {Map<String,Value> next=new HashMap<>(locals);next.put(id,value);return new State(next);}
        Value get(String id) {Value value=locals.get(id);if(value==null)throw new IllegalStateException("UNINITIALIZED_LOCAL: "+id);return value;}
    }
    private static final class TargetException extends RuntimeException { }
    private State state;
    private final List<Decision> decisions=new ArrayList<>();
    private final List<String> visited=new ArrayList<>();
    private Value returned;
    private final JavaPrimitive returnType;
    private PrimitiveExecution(Method method,Map<String,ModelValue> inputs) {
        returnType=method.returnType;
        Map<String,Value> initial=new HashMap<>();
        for(Parameter parameter:method.parameters) {
            ModelValue value=inputs.get(parameter.id);
            if(!parameter.javaType.accepts(value))
                throw new IllegalArgumentException("INVALID_INPUT: "+parameter.name);
            initial.put(parameter.id,new Value(value.sort,value.bits,Terms.variable(value.sort,parameter.id)));
        }
        state=new State(initial);
    }
    public static Outcome run(Method method,Map<String,ModelValue> inputs) {
        PrimitiveExecution execution=new PrimitiveExecution(method,inputs);
        try {
            execution.statement(method.body);
            if(execution.returned==null) throw new IllegalStateException("NO_RETURN");
            return new Outcome(execution.returned,"",execution.decisions,execution.visited);
        } catch(TargetException target) {
            return new Outcome(null,"java.lang.ArithmeticException",execution.decisions,execution.visited);
        }
    }
    private void statement(Stmt stmt) {
        if(returned!=null) return;
        visited.add(stmt.source.nodeId);
        switch(stmt.op) {
            case "block": for(Stmt child:stmt.children){statement(child);if(returned!=null)break;} return;
            case "eval": expression(stmt.expression);return;
            case "return": returned=convert(expression(stmt.expression),returnType);return;
            case "if": Value condition=expression(stmt.expression);statement(stmt.children.get(decide(condition,stmt.source)?0:1));return;
            default: throw new IllegalArgumentException("UNSUPPORTED_STATEMENT: "+stmt.op);
        }
    }
    private boolean decide(Value value,SourceRef ref) {
        if(value.sort!=Sort.BOOL) throw new IllegalArgumentException("NON_BOOLEAN_BRANCH");
        boolean taken=value.bits!=0;
        decisions.add(new Decision(ref.nodeId,value.term,taken));return taken;
    }
    private Value expression(Expr expr) {
        visited.add(expr.source.nodeId);
        Value result=expressionValue(expr);
        // Boolean expressions assigned/returned are coverage goals too, even
        // when they are not consumed by an if statement. Only record evaluated
        // expressions so short-circuited RHS effects remain absent.
        if(result.sort==Sort.BOOL && !expr.op.equals("literal")) decide(result,expr.source.derived("boolean-value",0));
        return result;
    }
    private Value expressionValue(Expr expr) {
        switch(expr.op) {
            case "literal": return literal(expr.sort,expr.literal);
            case "cast:int": case "cast:byte": case "cast:short": case "cast:char": case "cast:long": {
                Value arg=expression(expr.args.get(0));
                JavaPrimitive target=JavaPrimitive.valueOf(expr.op.substring(5).toUpperCase(Locale.ROOT));
                if(target.sort!=expr.sort)throw new IllegalArgumentException("INVALID_CAST_SORT");
                return convert(arg,target);
            }
            case "variable": return state.get(expr.variable);
            case "assign": {
                Value value=convert(expression(expr.args.get(0)),expr.storageType);state=state.put(expr.variable,value);return value;
            }
            case "?:": return convert(expression(expr.args.get(decide(expression(expr.args.get(0)),expr.source)?1:2)),JavaPrimitive.carrier(expr.sort));
            case "pre++": case "pre--": case "post++": case "post--": {
                Value old=state.get(expr.variable);
                Value value=convert(binary(expr.op.endsWith("++")?"+":"-",old,literal(Sort.INT32,1),Sort.INT32,expr.source),expr.storageType);
                state=state.put(expr.variable,value);return expr.op.startsWith("post")?old:value;
            }
            case "unary+": return expression(expr.args.get(0));
            case "unary-": case "unary!": case "unary~": {
                Value arg=expression(expr.args.get(0));
                String op=expr.op.equals("unary-")?"neg":expr.op.substring(5);
                long bits=op.equals("neg")?-arg.bits:op.equals("!")?(arg.bits==0?1:0):~arg.bits;
                return new Value(expr.sort,bits,Terms.op(op,expr.sort,arg.term));
            }
            default: break;
        }
        if(expr.op.endsWith("=") && Set.of("+=","-=","*=","/=","%=","&=","|=","^=","<<=",">>=",">>>=").contains(expr.op)) {
            Value old=state.get(expr.variable); // Read before RHS side effects, per Java compound assignment.
            Value rhs=expression(expr.args.get(0));
            Value value=convert(binary(expr.op.substring(0,expr.op.length()-1),old,rhs,expr.sort,expr.source),expr.storageType);
            state=state.put(expr.variable,value);return value;
        }
        Value value=expression(expr.args.get(0));
        for(int i=1;i<expr.args.size();i++) {
            if(expr.op.equals("&&") || expr.op.equals("||")) {
                boolean left=decide(value,expr.source.derived("short-circuit",i));
                if((expr.op.equals("&&")&&!left)||(expr.op.equals("||")&&left)) return value;
                value=expression(expr.args.get(i));
            } else value=binary(expr.op,value,expression(expr.args.get(i)),expr.sort,expr.source.derived("operator",i));
        }
        return value;
    }
    private Value binary(String op,Value left,Value right,Sort sort,SourceRef ref) {
        boolean shift=Set.of("<<",">>",">>>").contains(op);
        boolean comparison=Set.of("==","!=","<","<=",">",">=").contains(op);
        Sort promoted=left.sort==Sort.BOOL?Sort.BOOL:shift?left.sort:
                left.sort==Sort.INT64 || right.sort==Sort.INT64?Sort.INT64:Sort.INT32;
        left=convert(left,JavaPrimitive.carrier(promoted));
        right=convert(right,JavaPrimitive.carrier(promoted));
        long a=left.bits,b=right.bits,result;
        if(op.equals("/")||op.equals("%")) {
            Value nonzero=new Value(Sort.BOOL,b!=0?1:0,Terms.op("!=",Sort.BOOL,right.term,Terms.literal(promoted,0)));
            if(!decide(nonzero,ref.derived("divisor-nonzero",0))) throw new TargetException();
        }
        switch(op) {
            case "+": result=a+b;break; case "-": result=a-b;break; case "*": result=a*b;break;
            case "/": result=a/b;break; case "%": result=a%b;break;
            case "<<": result=promoted==Sort.INT64?a<<b:(int)a<<(int)b;break;
            case ">>": result=promoted==Sort.INT64?a>>b:(int)a>>(int)b;break;
            case ">>>": result=promoted==Sort.INT64?a>>>b:(int)a>>>(int)b;break;
            case "&": result=a&b;break; case "|": result=a|b;break; case "^": result=a^b;break;
            case "==": result=a==b?1:0;break; case "!=": result=a!=b?1:0;break;
            case "<": result=a<b?1:0;break; case "<=": result=a<=b?1:0;break;
            case ">": result=a>b?1:0;break; case ">=": result=a>=b?1:0;break;
            default: throw new IllegalArgumentException("UNSUPPORTED_OPERATOR: "+op);
        }
        Sort resultSort=comparison?Sort.BOOL:promoted;
        return new Value(resultSort,result,Terms.op(op,resultSort,left.term,right.term));
    }
    private static Value literal(Sort sort,long value) {return new Value(sort,value,Terms.literal(sort,value));}
    private static Value convert(Value value,JavaPrimitive type) {
        return new Value(type.sort,type.convert(value.bits),type.convert(value.term));
    }
}
