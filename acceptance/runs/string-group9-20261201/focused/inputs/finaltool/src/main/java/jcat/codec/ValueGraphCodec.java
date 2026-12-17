package jcat.codec;

import jcat.domain.JavaPrimitive;
import jcat.domain.BoxedRecord;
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
                } else if(type.endsWith("[]")) {
                    JavaPrimitive p=ValueGraph.primitive(type.substring(0,type.length()-2));
                    if(value.getClass()!=arrayClass(p))throw new IllegalArgumentException("ARRAY_RUNTIME_TYPE");
                    List<Value> items=new ArrayList<>();
                    for(int i=0;i<Array.getLength(value);i++)items.add(Value.primitive(p,PrimitiveCodec.decodeRuntime(p,Array.get(value,i)).bits));
                    node=purpose==ValueGraph.Purpose.INPUT?Node.array(p,items):Node.heapArray(p,items);
                } else throw new IllegalArgumentException("UNSUPPORTED_BOXED_ROOT");
                nodes.put(id,node);
            }
            roots.put(name,Value.ref(type,id));
        }
        return new ValueGraph(roots,nodes,purpose);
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
                JavaPrimitive type=ValueGraph.primitive(n.type.substring(0,n.type.length()-2));
                result=Array.newInstance(arrayClass(type).getComponentType(),n.length());
                for(int i=0;i<n.length();i++)Array.set(result,i,primitiveRuntime(n.elements.get(i)));
            }
            pool.put(entry.getKey(),result);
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
    private static Class<?> arrayClass(JavaPrimitive p) {
        switch(p) {
            case BYTE:return byte[].class;case SHORT:return short[].class;case CHAR:return char[].class;
            case INT:return int[].class;case LONG:return long[].class;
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
            } else {
                code.append("new ").append(n.type.substring(0,n.type.length()-2)).append("[]{");
                for(int k=0;k<n.length();k++){if(k>0)code.append(',');code.append(literal(n.elements.get(k)));}
                code.append('}');
            }
            code.append(';');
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
