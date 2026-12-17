package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.Semantics.SourceRef;
import jcat.domain.SolverContract.*;
import java.util.*;

/** Concrete + symbolic evaluation of one path over persistent local state. */
public final class PrimitiveExecution {
    public static final class Value {
        public final Sort sort; public final long bits; public final Term term;
        public final SymbolicReference reference;
        private final boolean modeledStringIdentity;
        public Value(Sort sort,long bits,Term term) {this.sort=sort;this.bits=JavaPrimitive.carrier(sort).convert(bits);this.term=term;reference=null;modeledStringIdentity=false;}
        public Value(long identity,Term term,SymbolicReference reference) {this(identity,term,reference,false);}
        private Value(long identity,Term term,SymbolicReference reference,boolean modeledStringIdentity) {
            this.sort=Sort.REFERENCE;bits=identity;this.term=term;this.reference=Objects.requireNonNull(reference);
            this.modeledStringIdentity=modeledStringIdentity;
        }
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
        public final List<String> cfgEdges;
        public final boolean partial;
        public final String boundNode;
        public final String boundReason;
        public final Map<String,Long> boundDetails;
        public final Map<String,ValueGraph.Node> heapNodes;
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited) {
            this(value,exception,decisions,visited,List.of(),false);
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges) {
            this(value,exception,decisions,visited,edges,false);
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges,boolean partial) {
            this(value,exception,decisions,visited,edges,partial,"");
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges,boolean partial,String boundNode) {
            this(value,exception,decisions,visited,edges,partial,boundNode,Map.of());
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges,boolean partial,String boundNode,
                Map<String,ValueGraph.Node> heapNodes) {
            this(value,exception,decisions,visited,edges,partial,boundNode,partial?"LOOP_BOUND":"",heapNodes);
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges,boolean partial,String boundNode,
                String boundReason,Map<String,ValueGraph.Node> heapNodes) {
            this(value,exception,decisions,visited,edges,partial,boundNode,boundReason,heapNodes,Map.of());
        }
        Outcome(Value value,String exception,List<Decision> decisions,List<String> visited,List<String> edges,boolean partial,String boundNode,
                String boundReason,Map<String,ValueGraph.Node> heapNodes,Map<String,Long> details) {
            this.boundDetails=Map.copyOf(details);
            this.value=value;this.exception=exception;this.decisions=List.copyOf(decisions);this.visited=List.copyOf(visited);
            cfgEdges=List.copyOf(edges);this.partial=partial;this.boundNode=boundNode;this.boundReason=boundReason;
            this.heapNodes=Map.copyOf(heapNodes);
        }
    }
    private static final class State {
        final Map<String,Value> locals;
        State(Map<String,Value> locals) {this.locals=Map.copyOf(locals);}
        State put(String id,Value value) {Map<String,Value> next=new HashMap<>(locals);next.put(id,value);return new State(next);}
        State declare(String id) {Map<String,Value> next=new HashMap<>(locals);next.remove(id);return new State(next);}
        Value get(String id) {Value value=locals.get(id);if(value==null)throw new IllegalStateException("UNINITIALIZED_LOCAL: "+id);return value;}
    }
    private static final class TargetException extends RuntimeException {
        final String type;
        TargetException(){this("java.lang.ArithmeticException");}
        TargetException(String type){this.type=type;}
    }
    private static final class LoopBound extends RuntimeException {
        final String node;
        final String reason;
        final Map<String,Long> details;
        LoopBound(String node) {this(node,"LOOP_BOUND");}
        LoopBound(String node,String reason) {this(node,reason,Map.of());}
        LoopBound(String node,String reason,Map<String,Long> details) {this.node=node;this.reason=reason;this.details=Map.copyOf(details);}
    }
    private State state;
    private final ExecutionBounds limits;
    private long allocatedCells=0;private int allocations=0;
    private Term allocatedCellsTerm=Terms.literal(Sort.INT32,0);
    private final List<Decision> decisions=new ArrayList<>();
    private final List<String> visited=new ArrayList<>();
    private final List<String> cfgEdges=new ArrayList<>();
    private final Map<String,Integer> loopIterations=new HashMap<>();
    private Value returned;
    private final JavaValueType returnType;
    private String pendingException="java.lang.ArithmeticException";
    private final Map<String,Integer> literals=new HashMap<>();
    private final Map<Long,SymbolicReference> heap=new HashMap<>();
    private TypedHeap typedHeap=new TypedHeap();
    private static final class ArrayWrite {
        final Term reference,index,value;final String component;
        ArrayWrite(Term reference,Term index,Term value,String component) {
            this.reference=reference;this.index=index;this.value=value;this.component=component;
        }
    }
    private final List<ArrayWrite> arrayWrites=new ArrayList<>();
    private final ReferenceInputs references;
    private final Map<String,ModelValue> inputs;
    private final Map<Long,SymbolicReference> arrayAllocations=new LinkedHashMap<>();
    private final Map<ObjectId,Long> allocatedArrayIds=new HashMap<>();
    private static final int RECTANGULAR_OBJECT_LIMIT=256;
    private long nextArrayId=-100000;
    private long nextStringId=-200000;
    private final boolean isVoid;
    private PrimitiveExecution(Method method,Map<String,ModelValue> inputs) {
        limits=method.bounds;
        returnType=method.valueType;
        isVoid=method.isVoid;
        Map<String,Value> initial=new HashMap<>();
        references=new ReferenceInputs(method);
        this.inputs=inputs;
        for(Parameter parameter:method.parameters) {
            ModelValue value=inputs.get(parameter.id);
            if(!parameter.valueType.accepts(value))
                throw new IllegalArgumentException("INVALID_INPUT: "+parameter.name);
            if(parameter.valueType.reference()) {
                SymbolicReference object=references.reference(parameter,inputs);
                initial.put(parameter.id,new Value(value.bits,Terms.variable(Sort.INT32,parameter.id),object));
                if(value.bits!=0 && !heap.containsKey(value.bits))putObject(value.bits,object,"input");
            } else initial.put(parameter.id,new Value(value.sort,value.bits,Terms.variable(value.sort,parameter.id)));
        }
        state=new State(initial);
    }
    public static Outcome run(Method method,Map<String,ModelValue> inputs) {
        return run(method,ControlFlowGraph.build(method,ControlFlowGraph.Coverage.BRANCH),inputs);
    }
    public static Outcome run(Method method,ControlFlowGraph graph,Map<String,ModelValue> inputs) {
        PrimitiveExecution execution=new PrimitiveExecution(method,inputs);
        try {
            execution.graph(graph);
            if(!method.isVoid && execution.returned==null) throw new IllegalStateException("NO_RETURN");
            return new Outcome(method.isVoid?null:execution.returned,"",execution.decisions,execution.visited,execution.cfgEdges,
                false,"",execution.heapNodes());
        } catch(TargetException target) {
            return new Outcome(null,target.type,execution.decisions,execution.visited,execution.cfgEdges,
                false,"",execution.heapNodes());
        } catch(LoopBound bound) {
            return new Outcome(null,"",execution.decisions,execution.visited,execution.cfgEdges,true,bound.node,bound.reason,execution.heapNodes(),bound.details);
        }
    }
    private Map<String,ValueGraph.Node> heapNodes() {
        Map<String,ValueGraph.Node> nodes=new TreeMap<>();
        for(TypedHeap.Record record:typedHeap.records())nodes.put(record.id.key,record.concrete);
        return nodes;
    }
    private void putObject(long numericId,SymbolicReference object,String provenance) {
        heap.put(numericId,object);
        if(object.node!=null) {
            long version=0;
            try {version=typedHeap.get(object.refValue.objectId).version+1;}
            catch(IllegalArgumentException absent) {if(!absent.getMessage().startsWith("DANGLING_HEAP_REFERENCE"))throw absent;}
            typedHeap=typedHeap.put(new TypedHeap.Record(object.refValue.objectId,object.node,
                object.stringContent,object.typedArrayContent,object.boxedRecord,version,provenance));
        }
    }
    private void graph(ControlFlowGraph graph) {
        String current=graph.entry;
        int steps=0;
        while(!current.equals(graph.exit)) {
            if(++steps>10000)throw new IllegalStateException("CFG_STEP_GUARD");
            ControlFlowGraph.Node node=graph.nodes.get(current);visited.add(node.id);
            if(node.kind==ControlFlowGraph.Kind.THROW)throw new TargetException(pendingException);
            ControlFlowGraph.Edge edge;
            try {
                switch(node.kind) {
                    case DECLARE:
                        if(node.expression==null || !node.expression.op.equals("declare") || node.expression.variable.isEmpty()
                                || !node.expression.args.isEmpty())throw new IllegalStateException("INVALID_LOCAL_DECLARATION");
                        state=state.declare(node.expression.variable);edge=node.edges.get(0);break;
                    case THROW_STATEMENT:
                        for(Expr argument:node.expression.args)expression(argument);
                        throw new TargetException(node.expression.variable);
                    case EVAL: expression(node.expression);edge=node.edges.get(0);break;
                    case RETURN: returned=convert(expression(node.expression),returnType,node.source);
                        if(returned.sort==Sort.REFERENCE && BoxedRecord.supported(returned.reference.type) && returned.bits!=0 && !returned.reference.identitySupported)
                            throw new IllegalArgumentException("UNSUPPORTED_DERIVED_BOX_RETURN_IDENTITY");
                        edge=node.edges.get(0);break;
                    case DECISION: edge=node.edges.get(decide(expression(node.expression),node.decisionSource)?0:1);break;
                    case LOOP: case DO_LOOP: {
                        boolean taken=decide(expression(node.expression),node.decisionSource);
                        if(taken) {
                            int iterations=loopIterations.getOrDefault(node.id,node.kind==ControlFlowGraph.Kind.DO_LOOP?1:0);
                            if(iterations>=limits.loopLimit(node.source.start))throw new LoopBound(node.id,"LOOP_BOUND",Map.of("loopLimit",(long)limits.loopLimit(node.source.start)));
                            loopIterations.put(node.id,iterations+1);
                        }
                        edge=node.edges.get(taken?0:1);break;
                    }
                    case SWITCH: edge=dispatch(node);break;
                    case ENTRY: case CASE: case JUMP: edge=node.edges.get(0);break;
                    default:throw new IllegalStateException("INVALID_CFG_EXECUTION: "+node.kind);
                }
            } catch(LoopBound bound) {
                throw new LoopBound(node.id,bound.reason,bound.details);
            } catch(TargetException target) {
                pendingException=target.type;
                edge=node.edges.stream().filter(candidate->candidate.kind==ControlFlowGraph.EdgeKind.THROW).findFirst()
                    .orElseThrow(()->new IllegalStateException("MISSING_CFG_THROW_EDGE"));
            }
            cfgEdges.add(edge.id);current=edge.target;
        }
        visited.add(graph.exit);
    }
    private ControlFlowGraph.Edge dispatch(ControlFlowGraph.Node node) {
        Value selector=expression(node.expression); // Exactly once, before all comparisons.
        Term noMatch=Terms.literal(Sort.BOOL,1);boolean matched=false;
        for(ControlFlowGraph.Edge edge:node.edges)if(edge.kind==ControlFlowGraph.EdgeKind.CASE) {
            Term eq=Terms.op("==",Sort.BOOL,selector.term,Terms.literal(selector.sort,edge.caseValue));
            // Terms are already evaluated pure values; use the solver contract's
            // boolean conjunction, not the source-level short-circuit operator.
            noMatch=Terms.op("&",Sort.BOOL,noMatch,Terms.not(eq));
            matched|=selector.bits==edge.caseValue;
        }
        ControlFlowGraph.Edge selected=null;
        for(ControlFlowGraph.Edge edge:node.edges) {
            if(edge.kind==ControlFlowGraph.EdgeKind.THROW)continue;
            boolean isCase=edge.kind==ControlFlowGraph.EdgeKind.CASE;
            Value condition=isCase?new Value(Sort.BOOL,selector.bits==edge.caseValue?1:0,
                Terms.op("==",Sort.BOOL,selector.term,Terms.literal(selector.sort,edge.caseValue))):new Value(Sort.BOOL,matched?0:1,noMatch);
            // These are solver alternatives, not independent coverage branches.
            // Coverage credits only the single edge actually traversed below.
            if(decide(condition,edge.conditionSource)) {
                if(selected!=null)throw new IllegalStateException("AMBIGUOUS_SWITCH_DISPATCH");
                selected=edge;
            }
        }
        if(selected==null)throw new IllegalStateException("MISSING_SWITCH_DISPATCH");
        return selected;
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
            case "null":return new Value(0,Terms.literal(Sort.INT32,0),new SymbolicReference("",expr.valueType.keyword,null,null,List.of(),List.of(),true));
            case "string-literal":return stringLiteral(expr.variable,expr.source);
            case "array-length": {
                Value array=expression(expr.args.get(0));nonnull(array,expr.source);SymbolicReference object=arrayObject(array);
                return new Value(Sort.INT32,object.node.length(),object.length);
            }
            case "array-read": {
                Value array=expression(expr.args.get(0)),index=unbox(expression(expr.args.get(1)),expr.source);
                nonnull(array,expr.source);SymbolicReference object=arrayObject(array);
                bounds(new Value(array.bits,array.term,object),index,expr.source,"java.lang.ArrayIndexOutOfBoundsException");
                ValueGraph.Value v=object.node.elements.get((int)index.bits);
                Term selected=arrayContent(array).select(index.term);
                if(expr.valueType.reference())return selectArray(v,selected);
                return new Value(expr.sort,v.bits,selected);
            }
            case "array-new":return newArray(expr);
            case "array-init":return initializeArray(expr);
            case "array-write": {
                Value array=expression(expr.args.get(0));
                Value index=unbox(expression(expr.args.get(1)),expr.source);
                Value value=convert(expression(expr.args.get(2)),expr.valueType,expr.source);
                nonnull(array,expr.source);SymbolicReference object=arrayObject(array);
                bounds(new Value(array.bits,array.term,object),index,expr.source,"java.lang.ArrayIndexOutOfBoundsException");
                writeArray(array,index,value,expr.valueType.keyword,expr.source);
                return value;
            }
            case "string-concat": {
                Value left=expression(expr.args.get(0)),right=expression(expr.args.get(1));
                return concat(left,expr.args.get(0).valueType,right,expr.args.get(1).valueType,expr.source);
            }
            case "string+=": {
                Value old=state.get(expr.variable),rhs=expression(expr.args.get(0));
                Value value=concat(old,expr.valueType,rhs,expr.args.get(0).valueType,expr.source);
                state=state.put(expr.variable,value);return value;
            }
            case "literal": return literal(expr.sort,expr.literal);
            case "cast:int": case "cast:byte": case "cast:short": case "cast:char": case "cast:long": {
                Value arg=unbox(expression(expr.args.get(0)),expr.source);
                JavaPrimitive target=JavaPrimitive.valueOf(expr.op.substring(5).toUpperCase(Locale.ROOT));
                if(target.sort!=expr.sort)throw new IllegalArgumentException("INVALID_CAST_SORT");
                return convert(arg,target);
            }
            case "convert":return convert(expression(expr.args.get(0)),expr.valueType,expr.source);
            case "variable": return state.get(expr.variable);
            case "assign": {
                Value value=convert(expression(expr.args.get(0)),expr.valueType,expr.source);state=state.put(expr.variable,value);return value;
            }
            case "?:": return convert(expression(expr.args.get(decide(expression(expr.args.get(0)),expr.source)?1:2)),expr.valueType,expr.source);
            case "pre++": case "pre--": case "post++": case "post--": {
                Value old=state.get(expr.variable);
                Value value=convert(binary(expr.op.endsWith("++")?"+":"-",old,literal(Sort.INT32,1),Sort.INT32,expr.source),expr.storageType);
                state=state.put(expr.variable,value);return expr.op.startsWith("post")?old:value;
            }
            case "unary+": return unbox(expression(expr.args.get(0)),expr.source);
            case "unary-": case "unary!": case "unary~": {
                Value arg=unbox(expression(expr.args.get(0)),expr.source);
                String op=expr.op.equals("unary-")?"neg":expr.op.substring(5);
                long bits=op.equals("neg")?-arg.bits:op.equals("!")?(arg.bits==0?1:0):~arg.bits;
                return new Value(expr.sort,bits,Terms.op(op,expr.sort,arg.term));
            }
            default: break;
        }
        if(expr.op.startsWith("array-update:") || expr.op.startsWith("array-update-saved:")) {
            boolean saved=expr.op.startsWith("array-update-saved:");
            String op=expr.op.substring(saved?19:13);
            Value array=expression(expr.args.get(0)),index=unbox(expression(expr.args.get(1)),expr.source);
            JavaPrimitive component=expr.storageType;Value old;
            if(saved)old=expression(expr.args.get(2));
            else {
                nonnull(array,expr.source);SymbolicReference object=arrayObject(array);
                bounds(new Value(array.bits,array.term,object),index,expr.source,"java.lang.ArrayIndexOutOfBoundsException");
                old=new Value(component.sort,object.node.elements.get((int)index.bits).bits,
                    arrayContent(array).select(index.term));
            }
            boolean increment=op.startsWith("pre") || op.startsWith("post");
            Value rhs=increment?literal(Sort.INT32,1):expression(expr.args.get(saved?3:2));
            String binaryOp=increment?(op.endsWith("++")?"+":"-"):op.substring(0,op.length()-1);
            Value value=convert(binary(binaryOp,old,rhs,component.sort,expr.source),component);
            writeArray(array,index,value,component.keyword,expr.source);
            return op.startsWith("post")?old:value;
        }
        if(expr.op.startsWith("lib:"))return library(expr);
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
            } else value=binary(expr.op,value,expression(expr.args.get(i)),expr.sort,expr.operatorSources.get(i-1));
        }
        return value;
    }
    private void writeArray(Value array,Value index,Value value,String component,SourceRef source) {
        // Use the saved location but the latest heap: RHS writes through aliases survive.
        SymbolicReference object=arrayObject(array);
        List<ValueGraph.Value> elements=new ArrayList<>(object.node.elements);
        elements.set((int)index.bits,arrayElement(component,value));
        ArrayTerm content=arrayContent(array).store(index.term,value.term);
        arrayWrites.add(new ArrayWrite(array.term,index.term,value.term,component));
        putObject(array.bits,new SymbolicReference(object.refValue,ValueGraph.Node.heapArray(object.type,elements),null,
            content,object.length,object.identitySupported),"array-write:"+source.nodeId);
    }
    private StringTerm stringConversion(Value value,JavaValueType type) {
        if(value.sort==Sort.REFERENCE) {
            if(value.term.operator.equals("const:0"))return StringTerm.literal("null");
            if(!value.reference.type.equals("java.lang.String") || value.reference.stringContent==null)
                throw new IllegalArgumentException("UNSUPPORTED_STRING_CONVERSION");
            return StringTerm.of(ReferenceInputs.ite(Terms.op("==",Sort.BOOL,value.term,Terms.literal(Sort.INT32,0)),
                StringTerm.literal("null").term,value.reference.stringContent.term));
        }
        if(type.primitive==JavaPrimitive.CHAR)return StringTerm.of(Terms.op("seq-char",Sort.STRING_SEQ,value.term));
        if(type.primitive==JavaPrimitive.INT)return StringTerm.of(Terms.op("seq-int32",Sort.STRING_SEQ,value.term));
        throw new IllegalArgumentException("UNSUPPORTED_STRING_CONVERSION");
    }
    private String concreteString(Value value,JavaValueType type) {
        if(value.sort==Sort.REFERENCE)return value.bits==0?"null":value.reference.node.text;
        return type.primitive==JavaPrimitive.CHAR?String.valueOf((char)value.bits):String.valueOf((int)value.bits);
    }
    private Value concat(Value left,JavaValueType leftType,Value right,JavaValueType rightType,SourceRef source) {
        String text=concreteString(left,leftType)+concreteString(right,rightType);
        StringTerm content=stringConversion(left,leftType).concat(stringConversion(right,rightType));
        requireStringBound(text.length()<=ExecutionBounds.STRING_UTF16,content.withinBound(),source);
        return allocateString(text,content,source,"concat",true,false);
    }
    private void requireStringBound(boolean fits,Term constraint,SourceRef source) {
        if(!decide(new Value(Sort.BOOL,fits?1:0,constraint),source.derived("string-within-bound",0)))
            throw new LoopBound(source.nodeId,"STRING_BOUND");
    }
    private Value stringLiteral(String text,SourceRef source) {
        int id=literals.computeIfAbsent(text,key->-1-literals.size());
        StringTerm content=StringTerm.literal(text);
        SymbolicReference literal=new SymbolicReference(RefValue.of("java.lang.String",
            new ObjectId(ObjectId.Kind.STRING,"literal:"+(-id))),ValueGraph.Node.string(text),
            content,null,content.length(),false);
        if(!heap.containsKey((long)id))putObject(id,literal,"literal:"+source.nodeId);
        return new Value(id,Terms.literal(Sort.INT32,id),literal);
    }
    private Value allocateString(String text,StringTerm content,SourceRef source,String kind,
                                 boolean identitySupported,boolean modeledIdentity) {
        long id=nextStringId--;
        SymbolicReference object=new SymbolicReference(RefValue.of("java.lang.String",
            new ObjectId(ObjectId.Kind.STRING,kind+":"+source.nodeId+":"+(-id))),ValueGraph.Node.string(text),
            content,null,content.length(),identitySupported);
        putObject(id,object,kind+":"+source.nodeId);
        return new Value(id,Terms.literal(Sort.INT32,id),object,modeledIdentity);
    }
    private static boolean stringLiteralIdentity(Value value) {
        return value.reference.refValue.objectId!=null && value.reference.refValue.objectId.kind==ObjectId.Kind.STRING &&
            value.reference.id.startsWith("literal:");
    }
    private static Value modeledStringAlias(Value value) {
        SymbolicReference ref=value.reference;
        if(!ref.identitySupported && !stringLiteralIdentity(value))return value;
        if(!ref.identitySupported)ref=new SymbolicReference(ref.refValue,ref.node,ref.stringContent,null,ref.length,true);
        return new Value(value.bits,value.term,ref,true);
    }
    private static boolean usableIdentity(Value value,Value other) {
        return value.reference.identitySupported || other.modeledStringIdentity && stringLiteralIdentity(value);
    }
    private Value binary(String op,Value left,Value right,Sort sort,SourceRef ref) {
        if(left.sort==Sort.REFERENCE || right.sort==Sort.REFERENCE) {
            if((op.equals("==") || op.equals("!=")) && left.sort==Sort.REFERENCE && right.sort==Sort.REFERENCE) {
                if(left.bits!=0 && right.bits!=0 && (!usableIdentity(left,right) || !usableIdentity(right,left)))
                    throw new IllegalArgumentException("UNSUPPORTED_DERIVED_STRING_OR_BOX_IDENTITY");
                return new Value(Sort.BOOL,left.reference.refValue.sameObject(right.reference.refValue)==op.equals("==")?1:0,
                    Terms.op(op,Sort.BOOL,left.term,right.term));
            }
            left=unbox(left,ref);right=unbox(right,ref);
        }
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
    private Value convert(Value value,JavaValueType type,SourceRef ref) {
        if(!type.reference())return convert(unbox(value,ref),type.primitive);
        if(value.sort!=Sort.REFERENCE) {
            if(!BoxedRecord.supported(type.keyword))throw new IllegalArgumentException("UNSUPPORTED_BOXING_TARGET");
            return box(value,type.keyword,ref);
        }
        // A concrete null seed still has symbolic type/content/payload for future
        // models. Identity and widening conversions must preserve that descriptor.
        if(type.keyword.equals("java.lang.Object") || ValueGraph.referenceAssignable(value.reference.type,type.keyword))return value;
        if(value.bits==0)
            return new Value(0,value.term,new SymbolicReference("",type.keyword,null,null,List.of(),List.of(),true));
        if(!type.keyword.equals("java.lang.Object") && !type.keyword.equals(value.reference.type))throw new IllegalArgumentException("REFERENCE_CONVERSION_TYPE");
        return value;
    }
    private Value unbox(Value value,SourceRef ref) {
        if(value.sort!=Sort.REFERENCE)return value;
        SymbolicReference r=value.reference;
        if(!BoxedRecord.supported(r.type))throw new IllegalArgumentException("UNSUPPORTED_UNBOX_TYPE");
        nonnull(value,ref);
        if(r.boxedRecord==null)throw new IllegalArgumentException("MISSING_BOXED_PAYLOAD");
        return new Value(r.boxedRecord.primitive.sort,r.boxedRecord.bits,r.boxedRecord.promoted());
    }
    private void nonnull(Value reference,SourceRef source) {
        if(reference.sort!=Sort.REFERENCE)throw new IllegalArgumentException("NON_REFERENCE_RECEIVER");
        if(!decide(new Value(Sort.BOOL,reference.bits!=0?1:0,Terms.op("!=",Sort.BOOL,reference.term,Terms.literal(Sort.INT32,0))),
                source.derived("receiver-nonnull",0)))throw new TargetException("java.lang.NullPointerException");
    }
    private SymbolicReference arrayObject(Value value) {
        if(value.sort!=Sort.REFERENCE || !value.reference.type.endsWith("[]"))
            throw new IllegalArgumentException("UNSUPPORTED_ARRAY_TYPE");
        SymbolicReference object=heap.get(value.bits);
        if(object==null || object.node==null)
            throw new IllegalStateException("ARRAY_HEAP_MISSING");
        // Concrete aliases share the latest content. Symbolic length/content
        // selection must still follow this expression's reference term: a
        // seed alias does not prove that the next solver model aliases roots.
        SymbolicReference root=value.reference;
        return new SymbolicReference(root.refValue,object.node,null,root.typedArrayContent,
            root.length,root.identitySupported);
    }
    private ArrayTerm arrayContent(Value reference) {
        ArrayTerm content=reference.reference.typedArrayContent;
        if(content==null)throw new IllegalArgumentException("MISSING_ARRAY_TERM");
        for(ArrayWrite write:arrayWrites) {
            if(!write.component.equals(content.component))continue;
            if(reference.term.operator.startsWith("const:") && write.reference.operator.startsWith("const:") &&
                    !reference.term.operator.equals(write.reference.operator))continue;
            Term condition=ReferenceInputs.eq(reference.term,write.reference);
            content=content.store(write.index,write.value).choose(condition,content);
        }
        return content;
    }
    private Value selectArray(ValueGraph.Value element,Term selected) {
        if(element.kind==ValueGraph.Kind.NULL)
            return new Value(0,selected,references.arrayReference(element.type,0,selected,inputs,null,arrayAllocations));
        ObjectId id=element.refValue.objectId;
        Long allocated=allocatedArrayIds.get(id);
        long identity=allocated==null?references.inputArraySlot(id):allocated;
        SymbolicReference object=heap.get(identity);
        SymbolicReference result=references.arrayReference(element.type,identity,selected,inputs,object,arrayAllocations);
        if(object==null)putObject(identity,result,"input-child");
        return new Value(identity,selected,result);
    }
    private static ValueGraph.Value arrayElement(String component,Value value) {
        if(!component.endsWith("[]"))return ValueGraph.Value.primitive(ValueGraph.primitive(component),value.bits);
        return value.bits==0?ValueGraph.Value.nil(component):ValueGraph.Value.ref(component,value.reference.id);
    }
    private static List<ValueGraph.Value> zeroElements(String component,int length) {
        ValueGraph.Value zero=component.endsWith("[]")?ValueGraph.Value.nil(component):
            ValueGraph.Value.primitive(ValueGraph.primitive(component),0);
        return new ArrayList<>(Collections.nCopies(length,zero));
    }

    private Value newArray(Expr expr) {
        List<Value> dimensions=new ArrayList<>();
        // Java evaluates all dimension expressions before checking for negative sizes.
        for(Expr dimension:expr.args) {
            Value length=unbox(expression(dimension),expr.source);
            if(length.sort!=Sort.INT32)throw new IllegalArgumentException("ARRAY_LENGTH_TYPE");
            dimensions.add(length);
        }
        for(int i=0;i<dimensions.size();i++) {
            Value length=dimensions.get(i);
            if(!decide(new Value(Sort.BOOL,length.bits>=0?1:0,
                    Terms.op(">=",Sort.BOOL,length.term,Terms.literal(Sort.INT32,0))),
                    expr.source.derived("array-size-nonnegative",i)))throw new TargetException("java.lang.NegativeArraySizeException");
        }
        long objects=1,cells=allocatedCells,totalObjects=0;
        Term cellsTerm=allocatedCellsTerm;
        for(int i=0;i<dimensions.size() && objects>0;i++) {
            Value length=dimensions.get(i);
            totalObjects+=objects;
            cells+=objects*length.bits;
            Term added=objects==1?length.term:Terms.op("*",Sort.INT32,Terms.literal(Sort.INT32,objects),length.term);
            cellsTerm=Terms.op("+",Sort.INT32,cellsTerm,added);
            boolean rectangularBound=dimensions.size()==1 || totalObjects<=RECTANGULAR_OBJECT_LIMIT;
            boolean objectBound=totalObjects+allocations<=limits.allocations && rectangularBound;
            Term within=Terms.op("&",Sort.BOOL,Terms.op("<=",Sort.BOOL,length.term,Terms.literal(Sort.INT32,limits.arrayLength)),
                Terms.op("&",Sort.BOOL,limits.allocatedCells==Long.MAX_VALUE?Terms.literal(Sort.BOOL,1):
                    Terms.op("<=",Sort.BOOL,cellsTerm,Terms.literal(Sort.INT32,limits.allocatedCells)),
                    Terms.literal(Sort.BOOL,objectBound?1:0)));
            if(!decide(new Value(Sort.BOOL,length.bits<=limits.arrayLength && cells<=limits.allocatedCells && objectBound?1:0,within),
                    expr.source.derived("array-size-within-bound",i))) {
                LoopBound bound=heapBound(expr.source.nodeId,length.bits);
                if(rectangularBound)throw bound;
                Map<String,Long> details=new TreeMap<>(bound.details);
                details.put("requestedRectangularObjects",totalObjects);
                details.put("rectangularObjectLimit",(long)RECTANGULAR_OBJECT_LIMIT);
                throw new LoopBound(bound.node,bound.reason,details);
            }
            // Each observed outer size determines how many distinct objects this path allocates.
            // Concolic exploration can negate this guard and construct a different shape.
            if(i+1<dimensions.size() && !length.term.operator.startsWith("const:"))
                decide(new Value(Sort.BOOL,1,ReferenceInputs.eq(length.term,Terms.literal(Sort.INT32,length.bits))),
                    expr.source.derived("array-allocation-shape",i));
            objects*=length.bits;
        }
        return allocateDimensions(expr.valueType.keyword,dimensions,0,expr.source);
    }
    private Value allocateDimensions(String type,List<Value> dimensions,int depth,SourceRef source) {
        String component=ValueGraph.arrayComponent(type);
        Value length=dimensions.get(depth);
        List<ValueGraph.Value> elements=zeroElements(component,(int)length.bits);
        ArrayTerm content=ArrayTerm.zero(component);
        if(depth+1<dimensions.size()) {
            for(int i=0;i<elements.size();i++) {
                Value child=allocateDimensions(component,dimensions,depth+1,source);
                elements.set(i,arrayElement(component,child));
                content=content.store(Terms.literal(Sort.INT32,i),child.term);
            }
        }
        return allocateArray(ValueGraph.Node.heapArray(type,elements),length.term,content,source);
    }
    private Value initializeArray(Expr expr) {
        String type=expr.valueType.keyword,component=ValueGraph.arrayComponent(type);
        int size=expr.args.size();
        if(size>limits.arrayLength || allocatedCells+size>limits.allocatedCells || allocations>=limits.allocations)
            throw heapBound(expr.source.nodeId,size);
        List<ValueGraph.Value> elements=zeroElements(component,size);
        ArrayTerm content=ArrayTerm.zero(component);
        Term length=Terms.literal(Sort.INT32,size);
        Value array=allocateArray(ValueGraph.Node.heapArray(type,elements),length,content,expr.source);
        JavaValueType componentType=component.endsWith("[]")?JavaValueType.reference(component):
            JavaValueType.of(ValueGraph.primitive(component));
        for(int i=0;i<size;i++) {
            Value item=convert(expression(expr.args.get(i)),componentType,expr.source);
            elements.set(i,arrayElement(component,item));
            content=content.store(Terms.literal(Sort.INT32,i),item.term);
        }
        return saveAllocation(array.bits,ValueGraph.Node.heapArray(type,elements),length,content,expr.source);
    }
    private LoopBound heapBound(String node,long requested) {
        return new LoopBound(node,limits.scoped()?"INTERNAL_HEAP_BOUND":"CONTAINER_BOUND",Map.of("requestedLength",requested,"allocatedCells",allocatedCells,"allocations",(long)allocations,
            "arrayLengthLimit",(long)limits.arrayLength,"cellLimit",limits.allocatedCells,"allocationLimit",(long)limits.allocations));
    }
    private Value allocateArray(ValueGraph.Node node,Term length,ArrayTerm content,SourceRef source) {
        allocatedCells+=node.length();allocations++;
        allocatedCellsTerm=Terms.op("+",Sort.INT32,allocatedCellsTerm,length);
        return saveAllocation(nextArrayId--,node,length,content,source);
    }
    private Value saveAllocation(long id,ValueGraph.Node node,Term length,ArrayTerm content,SourceRef source) {
        SymbolicReference object=new SymbolicReference(RefValue.of(node.type,
            new ObjectId(ObjectId.Kind.ARRAY,"allocated:"+source.nodeId+":"+(-id))),node,null,content,length,true);
        arrayAllocations.put(id,object);
        allocatedArrayIds.put(object.refValue.objectId,id);
        putObject(id,object,"allocated:"+source.nodeId);
        return new Value(id,Terms.literal(Sort.INT32,id),object);
    }
    private void bounds(Value reference,Value index,SourceRef source,String exception) {
        Term valid=Terms.op("&",Sort.BOOL,Terms.op(">=",Sort.BOOL,index.term,Terms.literal(Sort.INT32,0)),
            Terms.op("<",Sort.BOOL,index.term,reference.reference.length));
        boolean ok=index.bits>=0 && index.bits<reference.reference.node.length();
        if(!decide(new Value(Sort.BOOL,ok?1:0,valid),source.derived("index-in-bounds",0)))throw new TargetException(exception);
    }
    private Value library(Expr expr) {
        List<Value> args=new ArrayList<>();for(Expr child:expr.args)args.add(expression(child));
        String model=expr.op.substring(4);
        if(model.equals("BOX_VALUE_OF"))return box(args.get(0),expr.valueType.keyword,expr.source);
        if(model.equals("BOX_COMPARE")) {
            Value a=args.get(0),b=args.get(1);
            if(expr.variable.equals("java.lang.Character"))return binary("-",a,b,Sort.INT32,expr.source);
            Term equal=Terms.op("==",Sort.BOOL,a.term,b.term);
            Term less=a.sort==Sort.BOOL?Terms.op("&",Sort.BOOL,Terms.not(a.term),b.term):Terms.op("<",Sort.BOOL,a.term,b.term);
            return new Value(Sort.INT32,a.bits==b.bits?0:a.bits<b.bits?-1:1,ReferenceInputs.ite(equal,Terms.literal(Sort.INT32,0),
                ReferenceInputs.ite(less,Terms.literal(Sort.INT32,-1),Terms.literal(Sort.INT32,1))));
        }
        if(model.startsWith("MATH_"))return math(model,args,expr);
        Value receiver=args.get(0);nonnull(receiver,expr.source);SymbolicReference r=receiver.reference;
        if(model.equals("BOX_VALUE"))return convert(unbox(receiver,expr.source),expr.valueType,expr.source);
        if(model.equals("BOX_EQUALS")) {
            Value other=args.get(1);
            if(other.sort!=Sort.REFERENCE)throw new IllegalArgumentException("BOX_EQUALS_ARGUMENT");
            if(other.term.operator.equals("const:0"))return literal(Sort.BOOL,0);
            if(!other.reference.type.equals(r.type))return literal(Sort.BOOL,0);
            Term payload=other.reference.boxedRecord==null?Terms.literal(BoxedRecord.payloadSort(r.type),0):other.reference.boxedRecord.payload;
            Term equal=Terms.op("&",Sort.BOOL,Terms.op("!=",Sort.BOOL,other.term,Terms.literal(Sort.INT32,0)),Terms.op("==",Sort.BOOL,r.boxedRecord.payload,payload));
            return new Value(Sort.BOOL,other.bits!=0 && r.boxedRecord.bits==other.reference.boxedRecord.bits?1:0,equal);
        }
        if(model.equals("STRING_LENGTH") || model.equals("LIST_SIZE"))return new Value(Sort.INT32,r.node.length(),r.length);
        if(model.equals("STRING_IS_EMPTY"))return new Value(Sort.BOOL,r.node.length()==0?1:0,
            Terms.op("==",Sort.BOOL,r.length,Terms.literal(Sort.INT32,0)));
        if(model.equals("STRING_CHAR_AT") || model.equals("LIST_GET")) {
            Value index=unbox(args.get(1),expr.source);bounds(receiver,index,expr.source,
                model.equals("STRING_CHAR_AT")?"java.lang.StringIndexOutOfBoundsException":"java.lang.IndexOutOfBoundsException");
            if(model.equals("STRING_CHAR_AT"))return new Value(Sort.INT32,r.node.text.charAt((int)index.bits),r.stringContent.charAt(index.term));
            ValueGraph.Value v=r.node.elements.get((int)index.bits);
            long id=nextBoxId--;
            boolean nil=v.kind==ValueGraph.Kind.NULL;
            Term identity=ReferenceInputs.ite(r.nilAt(index.term),Terms.literal(Sort.INT32,0),Terms.literal(Sort.INT32,id));
            BoxedRecord payload=new BoxedRecord("java.lang.Integer",nil?0:v.bits,r.at(index.term));
            SymbolicReference box=new SymbolicReference(nil?RefValue.nil("java.lang.Integer"):RefValue.of("java.lang.Integer",
                new ObjectId(ObjectId.Kind.BOXED,"list-element:"+r.id+":"+index.bits)),nil?null:ValueGraph.Node.boxed("java.lang.Integer",v.bits),payload,false);
            if(!nil)putObject(id,box,"list-get:"+expr.source.nodeId);
            return new Value(nil?0:id,identity,box);
        }
        if(model.equals("STRING_EQUALS")) {
            Value other=args.get(1);
            if(other.sort!=Sort.REFERENCE)throw new IllegalArgumentException("STRING_EQUALS_ARGUMENT");
            if(other.term.operator.equals("const:0"))return literal(Sort.BOOL,0);
            if(!other.reference.type.equals("java.lang.String"))return literal(Sort.BOOL,0);
            SymbolicReference b=other.reference;
            Term result=Terms.op("&",Sort.BOOL,Terms.op("!=",Sort.BOOL,other.term,Terms.literal(Sort.INT32,0)),
                r.stringContent.equal(b.stringContent));
            return new Value(Sort.BOOL,other.bits!=0 && r.node.text.equals(b.node.text)?1:0,result);
        }
        switch(model) {
            case "STRING_CONTAINS":
            case "STRING_STARTS_WITH":
            case "STRING_STARTS_WITH_OFFSET":
            case "STRING_ENDS_WITH":
            case "STRING_INDEX_OF":
            case "STRING_INDEX_OF_FROM":
            case "STRING_LAST_INDEX":
            case "STRING_LAST_INDEX_FROM":
                return stringSearch(model,r,args,expr.source);
            case "STRING_CONCAT":return stringConcatMethod(receiver,args.get(1),expr.source);
            case "STRING_COMPARE_TO":return stringCompare(r,args.get(1),expr.source);
            case "STRING_HASH_CODE":return new Value(Sort.INT32,r.node.text.hashCode(),r.stringContent.javaHash());
            case "STRING_REPLACE_CHAR":return stringReplace(receiver,args.get(1),args.get(2),expr.source);
            case "STRING_REPEAT":return stringRepeat(receiver,args.get(1),expr.source);
            case "STRING_TO_STRING":return modeledStringAlias(receiver);
            default:
                break;
        }
        boolean subSequence=model.equals("STRING_SUB_SEQUENCE");
        if(subSequence || model.equals("STRING_SUBSTRING") || model.equals("STRING_SUBSTRING_FROM")) {
            Value begin=unbox(args.get(1),expr.source),end=model.equals("STRING_SUBSTRING_FROM")?
                new Value(Sort.INT32,r.node.length(),r.length):unbox(args.get(2),expr.source);
            Term valid=Terms.op("&",Sort.BOOL,Terms.op(">=",Sort.BOOL,begin.term,Terms.literal(Sort.INT32,0)),
                Terms.op("&",Sort.BOOL,Terms.op("<=",Sort.BOOL,begin.term,end.term),Terms.op("<=",Sort.BOOL,end.term,r.length)));
            boolean ok=begin.bits>=0 && begin.bits<=end.bits && end.bits<=r.node.length();
            if(!decide(new Value(Sort.BOOL,ok?1:0,valid),expr.source.derived("substring-in-bounds",0)))throw new TargetException("java.lang.StringIndexOutOfBoundsException");
            if(subSequence) {
                Term full=Terms.op("&",Sort.BOOL,ReferenceInputs.eq(begin.term,Terms.literal(Sort.INT32,0)),
                    ReferenceInputs.eq(end.term,r.length));
                if(decide(new Value(Sort.BOOL,begin.bits==0 && end.bits==r.node.length()?1:0,full),
                        expr.source.derived("full-slice",0)))return modeledStringAlias(receiver);
                if(decide(new Value(Sort.BOOL,begin.bits==end.bits?1:0,ReferenceInputs.eq(begin.term,end.term)),
                        expr.source.derived("empty-slice",0)))return modeledStringAlias(stringLiteral("",expr.source));
            }
            StringTerm content=r.stringContent.slice(begin.term,Terms.op("-",Sort.INT32,end.term,begin.term));
            return allocateString(r.node.text.substring((int)begin.bits,(int)end.bits),content,expr.source,
                subSequence?"subSequence":"substring",subSequence,subSequence);
        }
        throw new IllegalArgumentException("UNSUPPORTED_LIBRARY_MODEL");
    }
    private Value stringConcatMethod(Value receiver,Value argument,SourceRef source) {
        nonnull(argument,source.derived("concat-argument",0));
        if(decide(new Value(Sort.BOOL,argument.reference.node.length()==0?1:0,
                ReferenceInputs.eq(argument.reference.length,Terms.literal(Sort.INT32,0))),source.derived("empty-argument",0)))
            return modeledStringAlias(receiver);
        String text=receiver.reference.node.text.concat(argument.reference.node.text);
        StringTerm content=receiver.reference.stringContent.concat(argument.reference.stringContent);
        requireStringBound(text.length()<=ExecutionBounds.STRING_UTF16,content.withinBound(),source);
        return allocateString(text,content,source,"method-concat",true,true);
    }
    private Value stringCompare(SymbolicReference receiver,Value argument,SourceRef source) {
        nonnull(argument,source.derived("compare-argument",0));
        return new Value(Sort.INT32,receiver.node.text.compareTo(argument.reference.node.text),
            receiver.stringContent.compare(argument.reference.stringContent));
    }
    private Value stringReplace(Value receiver,Value oldChar,Value newChar,SourceRef source) {
        SymbolicReference ref=receiver.reference;
        String text=ref.node.text;
        char oldValue=(char)oldChar.bits, newValue=(char)newChar.bits;
        Term changes=Terms.op("&",Sort.BOOL,Terms.op("!=",Sort.BOOL,oldChar.term,newChar.term),
            ref.stringContent.contains(StringTerm.unit(oldChar.term)));
        if(!decide(new Value(Sort.BOOL,oldValue!=newValue && text.indexOf(oldValue)>=0?1:0,changes),
                source.derived("replacement-changes-text",0)))return modeledStringAlias(receiver);
        return allocateString(text.replace(oldValue,newValue),ref.stringContent.replace(oldChar.term,newChar.term),
            source,"replace",true,true);
    }
    private Value stringRepeat(Value receiver,Value count,SourceRef source) {
        Term zero=Terms.literal(Sort.INT32,0);
        if(!decide(new Value(Sort.BOOL,count.bits>=0?1:0,Terms.op(">=",Sort.BOOL,count.term,zero)),
                source.derived("repeat-count-nonnegative",0)))throw new TargetException("java.lang.IllegalArgumentException");
        Term one=Terms.literal(Sort.INT32,1);
        if(decide(new Value(Sort.BOOL,count.bits==1?1:0,ReferenceInputs.eq(count.term,one)),source.derived("repeat-once",0)))
            return modeledStringAlias(receiver);
        SymbolicReference ref=receiver.reference;
        Term empty=Terms.op("|",Sort.BOOL,ReferenceInputs.eq(count.term,zero),ReferenceInputs.eq(ref.length,zero));
        if(decide(new Value(Sort.BOOL,count.bits==0 || ref.node.length()==0?1:0,empty),source.derived("repeat-empty",0)))
            return modeledStringAlias(stringLiteral("",source));
        Term limit=Terms.op("/",Sort.INT32,Terms.literal(Sort.INT32,ExecutionBounds.STRING_UTF16),ref.length);
        requireStringBound(count.bits*ref.node.length()<=ExecutionBounds.STRING_UTF16,
            Terms.op("<=",Sort.BOOL,count.term,limit),source);
        return allocateString(ref.node.text.repeat((int)count.bits),ref.stringContent.repeat(count.term),source,"repeat",true,true);
    }
    private Value stringSearch(String model,SymbolicReference receiver,List<Value> args,SourceRef source) {
        Value offset=args.size()==3?args.get(2):literal(Sort.INT32,0);
        Term zero=Terms.literal(Sort.INT32,0);
        Term negative=Terms.op("<",Sort.BOOL,offset.term,zero);
        if(model.equals("STRING_STARTS_WITH_OFFSET") &&
                decide(new Value(Sort.BOOL,offset.bits<0?1:0,negative),source.derived("negative-offset",0))) {
            // The pinned JDK checks a negative offset before reading the prefix.
            return literal(Sort.BOOL,0);
        }

        Value argument=args.get(1);
        nonnull(argument,source.derived("string-search-argument",0));
        if(!argument.reference.type.equals("java.lang.String"))
            throw new IllegalArgumentException("UNSUPPORTED_STRING_SEARCH_ARGUMENT");
        String text=receiver.node.text, needle=argument.reference.node.text;
        StringTerm content=receiver.stringContent, pattern=argument.reference.stringContent;
        int from=(int)offset.bits;
        switch(model) {
            case "STRING_CONTAINS":
                return new Value(Sort.BOOL,text.contains(needle)?1:0,content.contains(pattern));
            case "STRING_STARTS_WITH":
                return new Value(Sort.BOOL,text.startsWith(needle)?1:0,content.startsWith(pattern));
            case "STRING_STARTS_WITH_OFFSET":
                Term valid=Terms.op("<=",Sort.BOOL,offset.term,receiver.length);
                Term remaining=Terms.op("-",Sort.INT32,receiver.length,offset.term);
                Term prefix=content.slice(offset.term,remaining).startsWith(pattern);
                return new Value(Sort.BOOL,text.startsWith(needle,from)?1:0,Terms.op("&",Sort.BOOL,valid,prefix));
            case "STRING_ENDS_WITH":
                return new Value(Sort.BOOL,text.endsWith(needle)?1:0,content.endsWith(pattern));
            case "STRING_INDEX_OF":
                return new Value(Sort.INT32,text.indexOf(needle),content.indexOf(pattern,zero));
            case "STRING_INDEX_OF_FROM":
                Term start=ReferenceInputs.ite(negative,zero,offset.term);
                Term empty=Terms.op("==",Sort.BOOL,pattern.length(),zero);
                Term pastEnd=Terms.op(">",Sort.BOOL,start,receiver.length);
                Term emptyIndex=ReferenceInputs.ite(pastEnd,receiver.length,start);
                Term index=ReferenceInputs.ite(empty,emptyIndex,content.indexOf(pattern,start));
                return new Value(Sort.INT32,text.indexOf(needle,from),index);
            case "STRING_LAST_INDEX":
                return new Value(Sort.INT32,text.lastIndexOf(needle),content.lastIndexOf(pattern,receiver.length));
            case "STRING_LAST_INDEX_FROM":
                return new Value(Sort.INT32,text.lastIndexOf(needle,from),content.lastIndexOf(pattern,offset.term));
            default:
                throw new IllegalArgumentException("UNSUPPORTED_STRING_SEARCH_MODEL");
        }
    }
    private long nextBoxId=-400000;
    private Value box(Value value,String type,SourceRef source) {
        JavaPrimitive primitive=BoxedRecord.primitive(type);
        if(value.sort!=primitive.sort)throw new IllegalArgumentException("UNSUPPORTED_BOXING_CONVERSION");
        Value payload=convert(value,primitive);
        boolean cached=type.equals("java.lang.Boolean") || payload.bits>= (type.equals("java.lang.Integer")?-128:0) && payload.bits<=127;
        long base=type.equals("java.lang.Integer")?-300000:type.equals("java.lang.Boolean")?-301000:-302000;
        long id=cached?base+payload.bits:nextBoxId--;
        Term idTerm;
        if(type.equals("java.lang.Boolean"))idTerm=ReferenceInputs.ite(payload.term,Terms.literal(Sort.INT32,base+1),Terms.literal(Sort.INT32,base));
        else {
            Term allowed=Terms.op("&",Sort.BOOL,Terms.op(">=",Sort.BOOL,payload.term,Terms.literal(Sort.INT32,type.equals("java.lang.Integer")?-128:0)),Terms.op("<=",Sort.BOOL,payload.term,Terms.literal(Sort.INT32,127)));
            idTerm=ReferenceInputs.ite(allowed,Terms.op("+",Sort.INT32,Terms.literal(Sort.INT32,base),payload.term),Terms.literal(Sort.INT32,id));
        }
        BoxedRecord record=new BoxedRecord(type,payload.bits,BoxedRecord.pack(type,payload.term));
        SymbolicReference object=new SymbolicReference(RefValue.of(type,new ObjectId(ObjectId.Kind.BOXED,
            cached?"cache:"+type+":"+payload.bits:"boxed:"+source.nodeId+":"+(-id))),ValueGraph.Node.boxed(type,payload.bits),record,cached);
        putObject(id,object,"boxing:"+source.nodeId);return new Value(id,idTerm,object);
    }
    private Value math(String model,List<Value> args,Expr expr) {
        Value a=args.get(0);Sort sort=a.sort;Term zero=Terms.literal(sort,0);
        if(model.equals("MATH_ABS"))return new Value(sort,a.bits<0?-a.bits:a.bits,ReferenceInputs.ite(Terms.op("<",Sort.BOOL,a.term,zero),Terms.op("neg",sort,a.term),a.term));
        Value b=args.get(1);
        if(model.equals("MATH_MIN") || model.equals("MATH_MAX")) {
            boolean min=model.equals("MATH_MIN");Term condition=Terms.op(min?"<=":">=",Sort.BOOL,a.term,b.term);
            return new Value(sort,(min?a.bits<=b.bits:a.bits>=b.bits)?a.bits:b.bits,ReferenceInputs.ite(condition,a.term,b.term));
        }
        String op=model.equals("MATH_ADD_EXACT")?"+":model.equals("MATH_SUBTRACT_EXACT")?"-":"*";
        java.math.BigInteger x=java.math.BigInteger.valueOf(a.bits),y=java.math.BigInteger.valueOf(b.bits);
        java.math.BigInteger result=op.equals("+")?x.add(y):op.equals("-")?x.subtract(y):x.multiply(y);
        JavaPrimitive type=JavaPrimitive.carrier(sort);boolean valid=result.compareTo(java.math.BigInteger.valueOf(type.min))>=0 && result.compareTo(java.math.BigInteger.valueOf(type.max))<=0;
        if(!decide(new Value(Sort.BOOL,valid?1:0,Terms.op("exact:"+op,Sort.BOOL,a.term,b.term)),expr.source.derived("exact-no-overflow",0)))throw new TargetException("java.lang.ArithmeticException");
        return new Value(sort,result.longValue(),Terms.op(op,sort,a.term,b.term));
    }
    private static Value literal(Sort sort,long value) {return new Value(sort,value,Terms.literal(sort,value));}
    private static Value convert(Value value,JavaPrimitive type) {
        return new Value(type.sort,type.convert(value.bits),type.convert(value.term));
    }
}
