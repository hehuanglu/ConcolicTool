package jcat.codec;

import jcat.domain.JavaPrimitive;
import jcat.domain.BoxedRecord;
import jcat.domain.ExecutionBounds;
import jcat.domain.ValueGraph;
import jcat.domain.ValueGraph.*;
import jcat.domain.SolverContract.ModelValue;
import java.lang.reflect.Array;
import java.util.*;

/** Runtime and source encoders share the same immutable, typed graph. */
public final class ValueGraphCodec {
    private ValueGraphCodec() {}
    public static ValueGraph fromRuntime(Map<String,String> types,Map<String,Object> values) {
        return fromRuntime(types,values,ValueGraph.Purpose.INPUT);
    }
    public static ValueGraph fromRuntime(Map<String,String> types,Map<String,Object> values,ValueGraph.Purpose purpose) {
        if(!types.keySet().equals(values.keySet()))throw new IllegalArgumentException("RUNTIME_ROOTS_MISMATCH");
        Map<String,Value> roots=new TreeMap<>();Map<String,Node> nodes=new TreeMap<>();
        IdentityHashMap<Object,String> identities=new IdentityHashMap<>();
        for(String name:new TreeSet<>(types.keySet())) {
            String type=types.get(name);Object value=values.get(name);
            if(!type.contains(".") && !type.endsWith("[]")) {
                JavaPrimitive p=ValueGraph.primitive(type);ModelValue v=PrimitiveCodec.decodeRuntime(p,value);
                roots.put(name,Value.primitive(p,v.bits));continue;
            }
            ValueGraph.requireReferenceType(type);
            if(type.endsWith("[]")) {
                roots.put(name,readArray(type,value,identities,nodes,purpose));
                continue;
            }
            if(value==null){roots.put(name,Value.nil(type));continue;}
            String id=identities.get(value);
            if(id==null) {
                id="r"+identities.size();identities.put(value,id);
                Node node;
                if(BoxedRecord.supported(type)) {
                    if(!value.getClass().getName().equals(type))throw new IllegalArgumentException("BOXED_RUNTIME_TYPE");
                    node=Node.boxed(type,PrimitiveCodec.decodeRuntime(BoxedRecord.primitive(type),value).bits);
                } else if(type.equals("java.lang.String") || type.equals("java.lang.CharSequence")) {
                    if(!(value instanceof String))throw new IllegalArgumentException("STRING_RUNTIME_TYPE");
                    node=Node.string((String)value);
                } else if(type.equals("java.util.List<java.lang.Integer>")) {
                    if(!(value instanceof List<?>))throw new IllegalArgumentException("LIST_RUNTIME_TYPE");
                    List<Value> items=new ArrayList<>();
                    for(Object item:(List<?>)value) {
                        if(item==null)items.add(Value.nil("java.lang.Integer"));
                        else if(item.getClass()==Integer.class)items.add(Value.primitive(JavaPrimitive.INT,(Integer)item));
                        else throw new IllegalArgumentException("LIST_RUNTIME_ELEMENT_TYPE");
                    }
                    node=Node.integers(items);
                } else throw new IllegalArgumentException("UNSUPPORTED_BOXED_ROOT");
                nodes.put(id,node);
            }
            roots.put(name,Value.ref(type,id));
        }
        return new ValueGraph(roots,nodes,purpose);
    }
    private static Value readArray(String type,Object value,IdentityHashMap<Object,String> identities,Map<String,Node> nodes,
                                   ValueGraph.Purpose purpose) {
        if(value==null)return Value.nil(type);
        if(value.getClass()!=arrayClass(type))throw new IllegalArgumentException("ARRAY_RUNTIME_TYPE");
        String id=identities.get(value);
        if(id==null) {
            int length=Array.getLength(value);
            if(purpose==ValueGraph.Purpose.INPUT && length>ExecutionBounds.INPUT_CONTAINER)
                throw new IllegalArgumentException("INPUT_CONTAINER_BOUND");
            if(length>ExecutionBounds.POST_ARRAY)throw new IllegalArgumentException("POST_STATE_ARRAY_BOUND");
            id="r"+identities.size();identities.put(value,id);
            String component=ValueGraph.arrayComponent(type);
            List<Value> items=new ArrayList<>(length);
            if(ValueGraph.nestedArray(type)) {
                for(int i=0;i<length;i++)items.add(readArray(component,Array.get(value,i),identities,nodes,purpose));
            } else {
                JavaPrimitive primitive=ValueGraph.primitive(component);
                for(int i=0;i<length;i++)
                    items.add(Value.primitive(primitive,PrimitiveCodec.decodeRuntime(primitive,Array.get(value,i)).bits));
            }
            nodes.put(id,Node.heapArray(type,items));
        }
        return Value.ref(type,id);
    }

    public static Map<String,Object> runtime(ValueGraph graph) {
        Map<String,Object> pool=new HashMap<>();
        for(Map.Entry<String,Node> entry:graph.nodes.entrySet()) {
            Node n=entry.getValue();Object result;
            if(BoxedRecord.supported(n.type))result=freshBox(n.type,n.elements.get(0).bits);
            else if(n.type.equals("java.lang.String"))result=new String(n.text.toCharArray());
            else if(n.type.equals("java.util.List<java.lang.Integer>")) {
                List<Integer> list=new ArrayList<>();
                for(Value v:n.elements)list.add(v.kind==Kind.NULL?null:(Integer)primitiveRuntime(v));
                result=list;
            } else {
                result=Array.newInstance(arrayClass(n.type).getComponentType(),n.length());
                if(!ValueGraph.nestedArray(n.type))
                    for(int i=0;i<n.length();i++)Array.set(result,i,primitiveRuntime(n.elements.get(i)));
            }
            pool.put(entry.getKey(),result);
        }
        for(Map.Entry<String,Node> entry:graph.nodes.entrySet()) {
            Node node=entry.getValue();
            if(!ValueGraph.nestedArray(node.type))continue;
            Object array=pool.get(entry.getKey());
            for(int i=0;i<node.length();i++) {
                Value item=node.elements.get(i);
                if(item.kind==Kind.REFERENCE)Array.set(array,i,pool.get(item.reference));
            }
        }
        Map<String,Object> roots=new TreeMap<>();
        for(Map.Entry<String,Value> e:graph.roots.entrySet()) {
            Value v=e.getValue();roots.put(e.getKey(),v.kind==Kind.NULL?null:v.kind==Kind.PRIMITIVE?primitiveRuntime(v):pool.get(v.reference));
        }
        return Collections.unmodifiableMap(roots);
    }
    @SuppressWarnings("deprecation")
    private static Object freshBox(String type,long bits) {
        switch(type) {
            case "java.lang.Integer":return new Integer((int)bits);
            case "java.lang.Boolean":return new Boolean(bits!=0);
            case "java.lang.Character":return new Character((char)bits);
            default:throw new IllegalArgumentException("UNSUPPORTED_BOX_TYPE");
        }
    }
    private static Object primitiveRuntime(Value v) {
        JavaPrimitive p=ValueGraph.primitive(v.type);return PrimitiveCodec.encodeRuntime(p,new ModelValue(p.sort,v.bits));
    }
    private static Class<?> arrayClass(String type) {
        if(ValueGraph.nestedArray(type)) {
            int bracket=type.indexOf('[');
            int rank=(type.length()-bracket)/2;
            Class<?> leaf=primitiveArrayClass(ValueGraph.primitive(type.substring(0,bracket))).getComponentType();
            return Array.newInstance(leaf,new int[rank]).getClass();
        }
        return primitiveArrayClass(ValueGraph.primitive(ValueGraph.arrayComponent(type)));
    }
    private static Class<?> primitiveArrayClass(JavaPrimitive p) {
        switch(p) {
            case BYTE:return byte[].class;case SHORT:return short[].class;case CHAR:return char[].class;
            case INT:return int[].class;case LONG:return long[].class;case BOOLEAN:return boolean[].class;
            default:throw new IllegalArgumentException("UNSUPPORTED_ARRAY_COMPONENT");
        }
    }
    public static final class Source {
        public final String declarations;
        public final SortedMap<String,String> roots;
        private Source(String declarations,SortedMap<String,String> roots) {
            this.declarations=declarations;this.roots=Collections.unmodifiableSortedMap(roots);
        }
    }
    public static Source source(ValueGraph graph) {
        StringBuilder code=new StringBuilder();Map<String,String> names=new HashMap<>();int i=0;
        for(Map.Entry<String,Node> e:graph.nodes.entrySet()) {
            String name="jcatRef"+i++;names.put(e.getKey(),name);Node n=e.getValue();
            code.append(n.type).append(' ').append(name).append('=');
            if(BoxedRecord.supported(n.type)) {
                code.append("new ").append(n.type).append('(').append(literal(n.elements.get(0))).append(')');
            } else if(n.type.equals("java.lang.String")) {
                code.append("new String(new char[]{");
                for(int k=0;k<n.text.length();k++){if(k>0)code.append(',');code.append("(char)").append((int)n.text.charAt(k));}
                code.append("})");
            } else if(n.type.equals("java.util.List<java.lang.Integer>")) {
                code.append("new java.util.ArrayList<java.lang.Integer>(java.util.Arrays.<java.lang.Integer>asList(");
                for(int k=0;k<n.length();k++){if(k>0)code.append(',');code.append(n.elements.get(k).kind==Kind.NULL?"(java.lang.Integer)null":literal(n.elements.get(k)));}
                code.append("))");
            } else if(ValueGraph.nestedArray(n.type)) {
                int bracket=n.type.indexOf('[');
                code.append("new ").append(n.type,0,bracket).append('[').append(n.length()).append(']')
                    .append(n.type.substring(bracket+2));
            } else {
                code.append("new ").append(ValueGraph.arrayComponent(n.type)).append("[]{");
                for(int k=0;k<n.length();k++){if(k>0)code.append(',');code.append(literal(n.elements.get(k)));}
                code.append('}');
            }
            code.append(';');
        }
        for(Map.Entry<String,Node> entry:graph.nodes.entrySet()) {
            Node node=entry.getValue();
            if(!ValueGraph.nestedArray(node.type))continue;
            for(int k=0;k<node.length();k++) {
                Value item=node.elements.get(k);
                if(item.kind==Kind.REFERENCE)code.append(names.get(entry.getKey())).append('[').append(k).append("]=")
                    .append(names.get(item.reference)).append(';');
            }
        }
        SortedMap<String,String> roots=new TreeMap<>();
        for(Map.Entry<String,Value> e:graph.roots.entrySet())roots.put(e.getKey(),e.getValue().kind==Kind.REFERENCE?names.get(e.getValue().reference):literal(e.getValue()));
        return new Source(code.toString(),roots);
    }
    private static String literal(Value value) {
        if(value.kind==Kind.NULL)return "null";
        if(value.kind!=Kind.PRIMITIVE)throw new IllegalArgumentException("UNSUPPORTED_NESTED_REFERENCE");
        JavaPrimitive p=ValueGraph.primitive(value.type);return PrimitiveCodec.javaLiteral(p,new ModelValue(p.sort,value.bits));
    }
}
