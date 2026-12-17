package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.domain.ValueGraph.*;
import java.util.*;

/** Bounded typed object pool. Parameter references select identities, not type names. */
public final class ReferenceInputs {
    private final Method method;
    private final ReferenceIdentityPool identities;
    public ReferenceInputs(Method method) {
        this.method=method;identities=new ReferenceIdentityPool(method);
    }
    private String symbol(int id,String role){return identities.symbol(id,role);}
    private int capacity(String type){return type.equals("java.lang.String")?16:8;}
    private JavaPrimitive element(String type) {
        return type.equals("java.util.List<java.lang.Integer>")?
            JavaPrimitive.INT:ValueGraph.primitive(type.substring(0,type.length()-2));
    }
    public Map<String,ModelValue> seed(){return decode(Map.of());}
    public Map<String,ModelValue> encode(ValueGraph graph) {
        for(Node node:graph.nodes.values())if(node.type.endsWith("[]")&&node.length()>ExecutionBounds.INPUT_CONTAINER)throw new IllegalArgumentException("INPUT_CONTAINER_BOUND");
        Map<String,ModelValue> values=new TreeMap<>(seed());Map<String,Integer> assigned=new HashMap<>();Set<Integer> used=new HashSet<>();
        Set<String> names=new HashSet<>();for(Parameter p:method.parameters)names.add(p.id);
        if(!names.equals(graph.roots.keySet()))throw new IllegalArgumentException("INPUT_GRAPH_ROOTS");
        for(Parameter p:method.parameters) {
            Value v=graph.roots.get(p.id);
            if(!v.type.equals(p.valueType.keyword))throw new IllegalArgumentException("INPUT_GRAPH_TYPE");
            if(!p.valueType.reference()) {
                if(v.kind!=Kind.PRIMITIVE)throw new IllegalArgumentException("INPUT_GRAPH_PRIMITIVE");
                values.put(p.id,new ModelValue(p.sort,v.bits));continue;
            }
            if(v.kind==Kind.NULL){values.put(p.id,new ModelValue(Sort.REFERENCE,0));continue;}
            if(v.kind!=Kind.REFERENCE)throw new IllegalArgumentException("INPUT_GRAPH_REFERENCE");
            Integer id=assigned.get(v.reference);
            if(id==null) {
                id=identities.slots().entrySet().stream().filter(e->e.getValue().equals(v.type) && !used.contains(e.getKey())).map(Map.Entry::getKey)
                    .findFirst().orElseThrow(()->new IllegalArgumentException("INPUT_GRAPH_POOL_CAPACITY"));
                assigned.put(v.reference,id);used.add(id);Node node=graph.node(v);
                if(BoxedRecord.supported(v.type))values.put(symbol(id,"payload"),new ModelValue(BoxedRecord.payloadSort(v.type),node.elements.get(0).bits));
                else if(v.type.equals("java.lang.String"))values.put(symbol(id,"content"),new ModelValue(node.text));
                else {
                JavaPrimitive type=element(v.type);
                values.put(symbol(id,"length"),new ModelValue(Sort.INT32,node.length()));
                for(int i=0;i<node.length();i++) {
                    long bits=node.elements.get(i).bits;
                    values.put(symbol(id,"element/"+i),new ModelValue(type.sort,bits));
                    if(node.type.equals("java.util.List<java.lang.Integer>"))values.put(symbol(id,"null/"+i),
                        new ModelValue(Sort.BOOL,node.elements.get(i).kind==Kind.NULL?1:0));
                }
                }
            }
            values.put(p.id,new ModelValue(Sort.REFERENCE,id));
        }
        return decode(values);
    }
    public Map<String,ModelValue> decode(Map<String,ModelValue> model) {
        Map<String,ModelValue> values=new TreeMap<>();
        for(Parameter p:method.parameters) {
            ModelValue v=model.get(p.id);
            if(p.valueType.reference() && v!=null && v.sort!=Sort.REFERENCE && v.sort!=Sort.INT32)
                throw new IllegalArgumentException("REFERENCE_MODEL_SORT");
            if(!p.valueType.reference() && v!=null && !p.javaType.accepts(v))
                throw new IllegalArgumentException("PRIMITIVE_MODEL_TYPE_OR_RANGE");
            values.put(p.id,p.valueType.reference()?new ModelValue(Sort.REFERENCE,v==null?0:v.bits):v==null?new ModelValue(p.sort,0):v);
        }
        for(Map.Entry<Integer,String> slot:identities.slots().entrySet()) {
            int id=slot.getKey();String type=slot.getValue();
            if(BoxedRecord.supported(type)) {
                put(values,model,symbol(id,"payload"),BoxedRecord.payloadSort(type));
                long bits=values.get(symbol(id,"payload")).bits;JavaPrimitive primitive=BoxedRecord.primitive(type);
                if(bits<primitive.min || bits>primitive.max)throw new IllegalArgumentException("BOXED_MODEL_RANGE");
                continue;
            }
            if(type.equals("java.lang.String")) {
                ModelValue content=model.getOrDefault(symbol(id,"content"),new ModelValue(""));
                if(content.sort!=Sort.STRING_SEQ || content.text==null || content.text.length()>16)
                    throw new IllegalArgumentException("REFERENCE_STRING_CONTENT");
                values.put(symbol(id,"content"),content);continue;
            }
            JavaPrimitive e=element(type);
            put(values,model,symbol(id,"length"),Sort.INT32);
            for(int i=0;i<capacity(type);i++) {
                put(values,model,symbol(id,"element/"+i),e.sort);
                if(type.equals("java.util.List<java.lang.Integer>"))put(values,model,symbol(id,"null/"+i),Sort.BOOL);
            }
        }
        // Validate every scoped pool slot, including currently unreachable model slots.
        for(Map.Entry<Integer,String> slot:identities.slots().entrySet())if(slot.getValue().endsWith("[]")) {
            long length=values.get(symbol(slot.getKey(),"length")).bits;
            if(length<0 || length>8)throw new IllegalArgumentException("REFERENCE_LENGTH_BOUND");
            JavaPrimitive component=element(slot.getValue());
            for(int i=0;i<8;i++)if(!component.accepts(values.get(symbol(slot.getKey(),"element/"+i))))
                throw new IllegalArgumentException("REFERENCE_ELEMENT_RANGE");
        }
        // Validate the decoded pool before it enters execution/materialization.
        for(Parameter p:method.parameters)if(p.valueType.reference())reference(p,values);
        return values;
    }
    private void put(Map<String,ModelValue> out,Map<String,ModelValue> model,String id,Sort sort) {
        ModelValue value=model.getOrDefault(id,new ModelValue(sort,0));
        if(value.sort!=sort)throw new IllegalArgumentException("REFERENCE_PROPERTY_SORT");out.put(id,value);
    }
    public List<Term> constraints() {
        List<Term> terms=new ArrayList<>(identities.constraints(method));
        for(Map.Entry<Integer,String> slot:identities.slots().entrySet()) {
            int id=slot.getKey();String type=slot.getValue();Term length=Terms.variable(Sort.INT32,symbol(id,"length"));
            if(BoxedRecord.supported(type)) {
                // BV32, Bool and unsigned BV16 encode the complete payload domains.
                continue;
            }
            if(type.equals("java.lang.String")) {
                terms.add(StringTerm.input(symbol(id,"content")).withinBound());
                continue;
            }
            terms.add(Terms.op(">=",Sort.BOOL,length,Terms.literal(Sort.INT32,0)));
            terms.add(Terms.op("<=",Sort.BOOL,length,Terms.literal(Sort.INT32,capacity(type))));
            JavaPrimitive e=element(type);
            for(int i=0;i<capacity(type);i++)terms.addAll(e.inputConstraints(symbol(id,"element/"+i)));
        }
        return terms;
    }
    public SymbolicReference reference(Parameter p,Map<String,ModelValue> values) {
        ModelValue input=values.get(p.id);
        if(!p.valueType.accepts(input))throw new IllegalArgumentException("INVALID_REFERENCE_INPUT");
        int selected=Math.toIntExact(input.bits);String type=p.valueType.keyword;
        RefValue resolved=identities.resolve(type,selected);
        Term ref=Terms.variable(Sort.INT32,p.id),length=Terms.literal(Sort.INT32,0);
        if(BoxedRecord.supported(type)) {
            Term payload=Terms.literal(BoxedRecord.payloadSort(type),0);
            for(Map.Entry<Integer,String> slot:identities.slots().entrySet())if(slot.getValue().equals(type))
                payload=ite(eq(ref,Terms.literal(Sort.INT32,slot.getKey())),Terms.variable(BoxedRecord.payloadSort(type),symbol(slot.getKey(),"payload")),payload);
            long bits=selected==0?0:values.get(symbol(selected,"payload")).bits;
            return new SymbolicReference(resolved,selected==0?null:Node.boxed(type,bits),new BoxedRecord(type,bits,payload),true);
        }
        if(type.equals("java.lang.String")) {
            Term content=StringTerm.literal("").term;
            for(Map.Entry<Integer,String> slot:identities.slots().entrySet())if(slot.getValue().equals(type)) {
                Term chosen=eq(ref,Terms.literal(Sort.INT32,slot.getKey()));
                content=ite(chosen,StringTerm.input(symbol(slot.getKey(),"content")).term,content);
            }
            StringTerm string=StringTerm.of(content);
            return new SymbolicReference(resolved,selected==0?null:node(selected,type,values),string,null,string.length(),true);
        }
        JavaPrimitive e=element(type);int cap=capacity(type);
        List<Term> elements=new ArrayList<>(Collections.nCopies(cap,Terms.literal(e.sort,0)));
        List<Term> nulls=new ArrayList<>(Collections.nCopies(cap,Terms.literal(Sort.BOOL,0)));
        ArrayTerm arrayContent=type.endsWith("[]")?ArrayTerm.zero(e):null;
        for(Map.Entry<Integer,String> slot:identities.slots().entrySet())if(slot.getValue().equals(type)) {
            int id=slot.getKey();Term chosen=eq(ref,Terms.literal(Sort.INT32,id));
            length=ite(chosen,Terms.variable(Sort.INT32,symbol(id,"length")),length);
            if(arrayContent!=null) {
                ArrayTerm slotContent=ArrayTerm.zero(e);
                for(int i=0;i<cap;i++)slotContent=slotContent.store(Terms.literal(Sort.INT32,i),Terms.variable(e.sort,symbol(id,"element/"+i)));
                arrayContent=slotContent.choose(chosen,arrayContent);
            }
            for(int i=0;i<cap;i++) {
                elements.set(i,ite(chosen,Terms.variable(e.sort,symbol(id,"element/"+i)),elements.get(i)));
                if(type.equals("java.util.List<java.lang.Integer>"))nulls.set(i,ite(chosen,Terms.variable(Sort.BOOL,symbol(id,"null/"+i)),nulls.get(i)));
            }
        }
        if(arrayContent!=null)return new SymbolicReference(resolved,selected==0?null:node(selected,type,values),null,arrayContent,length,true);
        return new SymbolicReference(selected==0?"":"pool:"+selected,type,selected==0?null:node(selected,type,values),length,elements,nulls,true);
    }
    private Node node(int id,String type,Map<String,ModelValue> values) {
        if(BoxedRecord.supported(type))return Node.boxed(type,values.get(symbol(id,"payload")).bits);
        if(type.equals("java.lang.String"))return Node.string(values.get(symbol(id,"content")).text);
        long size=values.get(symbol(id,"length")).bits;
        if(size<0 || size>capacity(type))throw new IllegalArgumentException("REFERENCE_LENGTH_BOUND");
        JavaPrimitive e=element(type);List<Value> elements=new ArrayList<>();StringBuilder text=new StringBuilder();
        for(int i=0;i<size;i++) {
            ModelValue v=values.get(symbol(id,"element/"+i));
            if(!e.accepts(v))throw new IllegalArgumentException("REFERENCE_ELEMENT_RANGE");
            if(type.equals("java.util.List<java.lang.Integer>") && values.get(symbol(id,"null/"+i)).bits==1)elements.add(Value.nil("java.lang.Integer"));
            else elements.add(Value.primitive(e,v.bits));
        }
        return type.equals("java.util.List<java.lang.Integer>")?
            Node.integers(elements):Node.array(e,elements);
    }
    /** Immutable caller inputs, never overlaid with expected heap writes. */
    public ValueGraph preGraph(Map<String,ModelValue> inputs) {return graph(inputs,null,Map.of());}
    /** Caller parameter roots plus the result over the expected final heap. */
    public ValueGraph postGraph(Map<String,ModelValue> inputs,PrimitiveExecution.Outcome outcome) {
        if(outcome.partial)throw new IllegalArgumentException("PARTIAL_OUTCOME_HAS_NO_POST_STATE");
        if(!outcome.exception.isEmpty() && outcome.value!=null)throw new IllegalArgumentException("EXCEPTION_OUTCOME_HAS_VALUE");
        if(outcome.exception.isEmpty() && !method.isVoid && outcome.value==null)throw new IllegalArgumentException("MISSING_OUTCOME_VALUE");
        if(method.isVoid && outcome.value!=null)throw new IllegalArgumentException("VOID_OUTCOME_HAS_VALUE");
        if(outcome.value!=null && (outcome.value.sort!=method.valueType.sort ||
                outcome.value.reference!=null && !ValueGraph.referenceAssignable(outcome.value.reference.type,method.valueType.keyword)))
            throw new IllegalArgumentException("OUTCOME_VALUE_TYPE");
        return graph(inputs,outcome.exception.isEmpty()?outcome.value:null,outcome.heapNodes,ValueGraph.Purpose.POST_STATE);
    }
    public ValueGraph graph(Map<String,ModelValue> inputs,PrimitiveExecution.Value outcome) {
        return graph(inputs,outcome,Map.of());
    }
    public ValueGraph graph(Map<String,ModelValue> inputs,PrimitiveExecution.Value outcome,Map<String,Node> heapNodes) {
        return graph(inputs,outcome,heapNodes,outcome==null?ValueGraph.Purpose.INPUT:ValueGraph.Purpose.POST_STATE);
    }
    private ValueGraph graph(Map<String,ModelValue> inputs,PrimitiveExecution.Value outcome,Map<String,Node> heapNodes,ValueGraph.Purpose purpose) {
        Map<String,Value> roots=new TreeMap<>();Map<String,Node> nodes=new TreeMap<>();
        for(Parameter p:method.parameters) {
            if(!p.valueType.reference())roots.put(p.id,Value.primitive(p.javaType,inputs.get(p.id).bits));
            else add(roots,nodes,p.id,reference(p,inputs),p.valueType.keyword);
        }
        if(outcome!=null) {
            if(outcome.sort==Sort.REFERENCE)add(roots,nodes,"$outcome",outcome.reference,method.valueType.keyword);
            else roots.put("$outcome",Value.primitive(method.returnType,outcome.bits));
        }
        for(String id:new ArrayList<>(nodes.keySet()))if(heapNodes.containsKey(id))nodes.put(id,heapNodes.get(id));
        return new ValueGraph(roots,nodes,purpose);
    }
    private void add(Map<String,Value> roots,Map<String,Node> nodes,String name,SymbolicReference ref,String declaredType) {
        if(ref.node==null)roots.put(name,Value.nil(declaredType));
        else {roots.put(name,Value.ref(declaredType,ref.id));nodes.put(ref.id,ref.node);}
    }
    public static Term eq(Term a,Term b){return Terms.op("==",Sort.BOOL,a,b);}
    public static Term ite(Term condition,Term yes,Term no) {
        if(condition.sort!=Sort.BOOL || yes.sort!=no.sort)throw new IllegalArgumentException("INVALID_ITE_SORT");
        return Terms.op("ite",yes.sort,condition,yes,no);
    }
}
