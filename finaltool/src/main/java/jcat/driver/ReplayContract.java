package jcat.driver;

import jcat.domain.ValueGraph;
import jcat.domain.ValueGraph.*;
import java.util.*;

/** Expected post-state adapter. Does not create the actual invocation inputs. */
public final class ReplayContract {
    private ReplayContract() {}
    public static String expectedInvocation(ValueGraph graph,Set<String> unchecked,String exception,String returnType) {
        return ReplayObservation.invocation(expected(graph,unchecked,exception),returnType,exception);
    }
    public static String expected(ValueGraph graph,Set<String> uncheckedAliases,String exception) {
        if(!uncheckedAliases.isEmpty() && (!uncheckedAliases.equals(Set.of("$outcome")) ||
                !graph.roots.containsKey("$outcome") || graph.roots.get("$outcome").kind!=Kind.REFERENCE ||
                !ReplayObservation.stringType(graph.roots.get("$outcome").type)))
            throw new IllegalArgumentException("UNSUPPORTED_ALIAS_MASK");
        Map<String,String> aliases=new HashMap<>();
        for(Map.Entry<String,Value> e:graph.roots.entrySet())if(e.getValue().kind==Kind.REFERENCE && !uncheckedAliases.contains(e.getKey()))
            aliases.putIfAbsent(e.getValue().reference,e.getKey());
        Set<String> nestedSeen=new HashSet<>();
        SortedMap<String,String> roots=new TreeMap<>();
        for(Map.Entry<String,Value> e:graph.roots.entrySet()) {
            Value v=e.getValue();String payload="\"kind\":"+ReplayObservation.quote(v.kind.name());
            if(v.kind==Kind.PRIMITIVE)payload+=",\"bits\":"+ReplayObservation.quote(Long.toString(v.bits));
            if(v.kind==Kind.REFERENCE) {
                payload+=",\"alias\":"+ReplayObservation.quote(uncheckedAliases.contains(e.getKey())?"unchecked:"+e.getKey():aliases.get(v.reference));
                Node n=graph.node(v);StringJoiner contents=new StringJoiner(",","[","]");
                if(n.type.equals("java.lang.String")) {
                    for(int i=0;i<n.text.length();i++)contents.add(Integer.toString(n.text.charAt(i)));
                    payload+=",\"units\":"+contents;
                } else if(n.type.endsWith("[][]")) {
                    payload+=",\"elements\":"+arrayElements(graph,n,aliases.get(v.reference),aliases,nestedSeen);
                } else {
                    for(Value item:n.elements)contents.add(item.kind==Kind.NULL?"null":ReplayObservation.quote(Long.toString(item.bits)));
                    payload+=",\"elements\":"+contents;
                }
            }
            roots.put(e.getKey(),"{\"type\":"+ReplayObservation.quote(v.type)+","+payload+"}");
        }
        return ReplayObservation.format(roots,uncheckedAliases,exception);
    }
    private static String arrayElements(ValueGraph graph,Node array,String path,Map<String,String> aliases,Set<String> seen) {
        StringJoiner items=new StringJoiner(",","[","]");
        for(int i=0;i<array.length();i++) {
            Value child=array.elements.get(i);
            if(child.kind==Kind.PRIMITIVE)items.add(ReplayObservation.quote(Long.toString(child.bits)));
            else if(child.kind==Kind.NULL)items.add("null");
            else {
                String childPath=path+"["+i+"]";
                String alias=aliases.computeIfAbsent(child.reference,unused->childPath);
                String payload="{\"alias\":"+ReplayObservation.quote(alias);
                if(seen.add(child.reference))payload+=",\"elements\":"+arrayElements(graph,graph.node(child),childPath,aliases,seen);
                items.add(payload+"}");
            }
        }
        return items.toString();
    }
}
