package jcat.domain;

import java.util.*;

/** Solver-neutral values. Reference identity is separate from node content. */
public final class ValueGraph {
    public enum Kind { PRIMITIVE, NULL, REFERENCE }
    public static final class Value {
        public final Kind kind;
        public final String type, reference;
        public final long bits;
        public final RefValue refValue;
        private Value(Kind kind,String type,long bits,String reference) {
            this.kind=kind;this.type=Objects.requireNonNull(type);this.bits=bits;this.reference=reference;
            this.refValue=kind==Kind.PRIMITIVE?null:kind==Kind.NULL?RefValue.nil(type):
                RefValue.of(type,new ObjectId(ObjectId.kindOf(type),reference));
        }
        public static Value primitive(JavaPrimitive type,long bits) {
            if(bits<type.min || bits>type.max)throw new IllegalArgumentException("VALUE_RANGE: "+type.keyword);
            return new Value(Kind.PRIMITIVE,type.keyword,bits,"");
        }
        public static Value nil(String type) {
            requireReferenceType(type);return new Value(Kind.NULL,type,0,"");
        }
        public static Value ref(String type,String id) {
            requireReferenceType(type);
            if(id==null || id.isEmpty())throw new IllegalArgumentException("MISSING_REFERENCE_ID");
            return new Value(Kind.REFERENCE,type,0,id);
        }
    }
    public static final class Node {
        public final String type, text;
        public final List<Value> elements;
        private Node(String type,String text,List<Value> elements) {
            requireReferenceType(type);this.type=type;this.text=text;this.elements=List.copyOf(elements);
        }
        public static Node string(String text) {
            Objects.requireNonNull(text);
            if(text.length()>16)throw new IllegalArgumentException("STRING_DOMAIN_BOUND");
            return new Node("java.lang.String",text,List.of());
        }
        public static Node array(JavaPrimitive component,List<Value> elements) {
            if(elements.size()>ExecutionBounds.INPUT_CONTAINER)throw new IllegalArgumentException("INPUT_CONTAINER_BOUND");
            return heapArray(component,elements);
        }
        public static Node heapArray(JavaPrimitive component,List<Value> elements) {
            if(elements.size()>ExecutionBounds.POST_ARRAY)throw new IllegalArgumentException("POST_STATE_ARRAY_BOUND");
            if(component==JavaPrimitive.BOOLEAN)throw new IllegalArgumentException("UNSUPPORTED_BOOLEAN_ARRAY");
            for(Value e:elements)if(e.kind!=Kind.PRIMITIVE || !e.type.equals(component.keyword))
                throw new IllegalArgumentException("ARRAY_ELEMENT_TYPE");
            return new Node(component.keyword+"[]","",elements);
        }
        public static Node boxed(String type,long bits) {
            JavaPrimitive primitive=BoxedRecord.primitive(type);
            return new Node(type,"",List.of(Value.primitive(primitive,bits)));
        }
        public static Node integers(List<Value> elements) {
            for(Value e:elements)if(!(e.kind==Kind.PRIMITIVE && e.type.equals("int")) &&
                    !(e.kind==Kind.NULL && e.type.equals("java.lang.Integer")))
                throw new IllegalArgumentException("LIST_ELEMENT_TYPE");
            return container("java.util.List<java.lang.Integer>",elements);
        }
        private static Node container(String type,List<Value> elements) {
            if(elements.size()>8)throw new IllegalArgumentException("CONTAINER_DOMAIN_BOUND");
            return new Node(type,"",elements);
        }
        public int length() {return type.equals("java.lang.String")?text.length():elements.size();}
    }
    public enum Purpose { INPUT, POST_STATE }
    public final Purpose purpose;
    public final SortedMap<String,Value> roots;
    public final SortedMap<String,Node> nodes;
    public ValueGraph(Map<String,Value> roots,Map<String,Node> nodes) {
        this(roots,nodes,Purpose.INPUT);
    }
    public ValueGraph(Map<String,Value> roots,Map<String,Node> nodes,Purpose purpose) {
        this.purpose=Objects.requireNonNull(purpose);
        for(Node node:nodes.values())if(node.type.endsWith("[]") && node.length()>(purpose==Purpose.INPUT?ExecutionBounds.INPUT_CONTAINER:ExecutionBounds.POST_ARRAY))
            throw new IllegalArgumentException(purpose==Purpose.INPUT?"INPUT_CONTAINER_BOUND":"POST_STATE_ARRAY_BOUND");
        // Zero-arity caller input is the empty graph; unreachable nodes still fail below.
        this.roots=Collections.unmodifiableSortedMap(new TreeMap<>(roots));
        this.nodes=Collections.unmodifiableSortedMap(new TreeMap<>(nodes));
        Set<String> used=new HashSet<>();
        for(Map.Entry<String,Value> e:this.roots.entrySet()) {
            if(e.getKey().isEmpty() || e.getValue()==null)throw new IllegalArgumentException("INVALID_VALUE_ROOT");
            Value v=e.getValue();
            if(v.kind==Kind.REFERENCE) {
                Node n=this.nodes.get(v.reference);
                if(n==null || !referenceAssignable(n.type,v.type))throw new IllegalArgumentException("DANGLING_OR_WRONG_REFERENCE");
                used.add(v.reference);
            }
        }
        if(!used.equals(this.nodes.keySet()))throw new IllegalArgumentException("UNREACHABLE_VALUE_NODE");
    }
    public Node node(Value value) {
        if(value.kind!=Kind.REFERENCE)throw new IllegalArgumentException("NOT_A_REFERENCE");
        Node node=nodes.get(value.reference);
        if(node==null || !referenceAssignable(node.type,value.type))throw new IllegalArgumentException("DANGLING_OR_WRONG_REFERENCE");
        return node;
    }
    public static JavaPrimitive primitive(String type) {
        for(JavaPrimitive p:JavaPrimitive.values())if(p.keyword.equals(type))return p;
        throw new IllegalArgumentException("UNSUPPORTED_PRIMITIVE_TYPE: "+type);
    }
    public static boolean referenceAssignable(String actual,String declared) {
        return actual.equals(declared) || actual.equals("java.lang.String") && declared.equals("java.lang.CharSequence");
    }
    public static void requireReferenceType(String type) {
        if(type.equals("java.lang.String") || type.equals("java.lang.CharSequence") || BoxedRecord.supported(type) ||
                type.equals("java.util.List<java.lang.Integer>"))return;
        if(type.endsWith("[]") && !type.substring(0,type.length()-2).equals("boolean")) {
            primitive(type.substring(0,type.length()-2));return;
        }
        throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_TYPE: "+type);
    }
}
