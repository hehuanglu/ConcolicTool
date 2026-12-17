package jcat.driver;

import java.lang.reflect.Array;
import java.util.*;

/** Independent JDK-only observation of caller roots after a single invocation.
 * Alias labels are the first sorted observable root, never JVM/hash/model IDs.
 * Formatting is transport only; this class has no access to model/expected graphs.
 */
public final class ReplayObservation {
    private ReplayObservation() {}
    public static String observeInvocation(Map<String,String> types,Map<String,Object> roots,
                                          Set<String> unchecked,String exception,String returnType) {
        return invocation(observe(types,roots,unchecked,exception),returnType,exception);
    }
    static String invocation(String observation,String returnType,String exception) {
        String kind=!exception.isEmpty()?"TARGET_EXCEPTION":returnType.equals("void")?"VOID":"VALUE";
        return observation.replace("\"schemaVersion\":2,", "\"schemaVersion\":3,\"returnType\":"+quote(returnType)
            +",\"outcomeKind\":"+quote(kind)+",");
    }
    public static String observe(Map<String,String> types,Map<String,Object> roots,
                                 Set<String> uncheckedAliases,String exception) {
        if(!types.keySet().equals(roots.keySet()))throw new IllegalArgumentException("OBSERVATION_ROOTS");
        if(!uncheckedAliases.isEmpty() && (!uncheckedAliases.equals(Set.of("$outcome")) ||
                types.containsKey("$outcome") && !stringType(types.get("$outcome"))))
            throw new IllegalArgumentException("UNSUPPORTED_ALIAS_MASK");
        IdentityHashMap<Object,String> aliases=new IdentityHashMap<>();
        for(String name:new TreeSet<>(types.keySet())) {
            Object value=roots.get(name);
            if(reference(types.get(name)) && value!=null && !uncheckedAliases.contains(name))aliases.putIfAbsent(value,name);
        }
        Set<Object> nestedSeen=Collections.newSetFromMap(new IdentityHashMap<>());
        SortedMap<String,String> values=new TreeMap<>();
        for(String name:new TreeSet<>(types.keySet())) {
            String type=types.get(name);Object value=roots.get(name);String payload;
            if(!reference(type))payload=primitive(type,value);
            else if(value==null)payload="\"kind\":\"NULL\"";
            else {
                String alias=uncheckedAliases.contains(name)?"unchecked:"+name:aliases.get(value);
                payload="\"kind\":\"REFERENCE\",\"alias\":"+quote(alias);
                if(stringType(type)) {
                    if(value.getClass()!=String.class)throw new IllegalArgumentException("OBSERVATION_STRING_TYPE");
                    String text=(String)value;StringJoiner units=new StringJoiner(",","[","]");
                    for(int i=0;i<text.length();i++)units.add(Integer.toString(text.charAt(i)));
                    payload+=",\"units\":"+units;
                } else if(type.equals("java.lang.Integer") || type.equals("java.lang.Boolean") || type.equals("java.lang.Character")) {
                    String primitive=type.equals("java.lang.Integer")?"int":type.equals("java.lang.Boolean")?"boolean":"char";
                    payload+=",\"elements\":["+quote(bits(primitive,value))+"]";
                } else if(type.endsWith("[][]")) {
                    payload+=",\"elements\":"+arrayElements(type,value,alias,aliases,nestedSeen);
                } else {
                    String component=type.endsWith("[]")?type.substring(0,type.length()-2):"int";
                    List<Object> elements=new ArrayList<>();
                    if(type.equals("java.util.List<java.lang.Integer>")) {
                        if(!(value instanceof List<?>))throw new IllegalArgumentException("OBSERVATION_LIST_TYPE");
                        elements.addAll((List<?>)value);
                    } else {
                        if(!value.getClass().isArray() || !value.getClass().getComponentType().getName().equals(component))
                            throw new IllegalArgumentException("OBSERVATION_ARRAY_TYPE");
                        for(int i=0;i<Array.getLength(value);i++)elements.add(Array.get(value,i));
                    }
                    StringJoiner items=new StringJoiner(",","[","]");
                    for(Object e:elements)items.add(e==null?"null":quote(bits(component,e)));
                    payload+=",\"elements\":"+items;
                }
            }
            values.put(name,"{\"type\":"+quote(type)+","+payload+"}");
        }
        return format(values,uncheckedAliases,exception);
    }
    private static String arrayElements(String type,Object array,String path,IdentityHashMap<Object,String> aliases,Set<Object> seen) {
        if(!array.getClass().getTypeName().equals(type))throw new IllegalArgumentException("OBSERVATION_ARRAY_TYPE");
        String component=type.substring(0,type.length()-2);
        StringJoiner items=new StringJoiner(",","[","]");
        for(int i=0;i<Array.getLength(array);i++) {
            Object child=Array.get(array,i);
            if(!component.endsWith("[]"))items.add(quote(bits(component,child)));
            else if(child==null)items.add("null");
            else {
                String childPath=path+"["+i+"]";
                String alias=aliases.computeIfAbsent(child,unused->childPath);
                String payload="{\"alias\":"+quote(alias);
                if(seen.add(child))payload+=",\"elements\":"+arrayElements(component,child,childPath,aliases,seen);
                items.add(payload+"}");
            }
        }
        return items.toString();
    }
    static boolean stringType(String type) {
        return type.equals("java.lang.String") || type.equals("java.lang.CharSequence");
    }
    private static boolean reference(String type) {return type.contains(".") || type.endsWith("[]");}
    private static String primitive(String type,Object value) {return "\"kind\":\"PRIMITIVE\",\"bits\":"+quote(bits(type,value));}
    private static String bits(String type,Object value) {
        Class<?> expected;
        switch(type) {
            case "boolean":expected=Boolean.class;break;case "byte":expected=Byte.class;break;
            case "short":expected=Short.class;break;case "char":expected=Character.class;break;
            case "int":expected=Integer.class;break;case "long":expected=Long.class;break;
            default:throw new IllegalArgumentException("OBSERVATION_PRIMITIVE_TYPE");
        }
        if(value==null || value.getClass()!=expected)throw new IllegalArgumentException("OBSERVATION_RUNTIME_TYPE: "+type);
        if(value instanceof Boolean)return (Boolean)value?"1":"0";
        if(value instanceof Character)return Integer.toString((Character)value);
        return value.toString();
    }
    static String format(SortedMap<String,String> roots,Set<String> unchecked,String exception) {
        StringJoiner items=new StringJoiner(",","{","}");roots.forEach((name,value)->items.add(quote(name)+":"+value));
        StringJoiner ignored=new StringJoiner(",","[","]");new TreeSet<>(unchecked).forEach(name->ignored.add(quote(name)));
        return "{\"schema\":\"jcat-replay-observation\",\"schemaVersion\":2,\"exception\":"+quote(exception)
            +",\"uncheckedAliasRoots\":"+ignored+",\"roots\":"+items+"}";
    }
    public static String quote(String text) {
        StringBuilder out=new StringBuilder("\"");
        for(int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if(c=='"' || c=='\\')out.append('\\').append(c);
            else if(c<32 || c>=127)out.append(String.format(Locale.ROOT,"\\u%04x",(int)c));
            else out.append(c);
        }
        return out.append('"').toString();
    }
}
