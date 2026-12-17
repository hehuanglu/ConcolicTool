package jcat.driver;
import jcat.domain.*;
import jcat.domain.ValueGraph.*;
import jcat.codec.*;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class ReplayContractTest {
    @Test public void canonicalAliasesIgnoreNumericIdsAndKeepCopiedObjectsDistinct() {
        int[] a={1};Map<String,String> types=Map.of("a","int[]","b","int[]","$outcome","int[]");
        Map<String,Object> actual=Map.of("a",a,"b",a,"$outcome",a);ValueGraph graph=ValueGraphCodec.fromRuntime(types,actual);
        Map<String,Value> roots=new TreeMap<>();graph.roots.forEach((name,v)->roots.put(name,Value.ref(v.type,"arbitrary-999")));
        ValueGraph renamed=new ValueGraph(roots,Map.of("arbitrary-999",graph.nodes.values().iterator().next()));
        assertEquals(ReplayContract.expected(renamed,Set.of(),""),ReplayObservation.observe(types,actual,Set.of(),""));
        Map<String,Object> copy=new TreeMap<>(actual);copy.put("$outcome",new int[]{1});assertNotEquals(ReplayContract.expected(renamed,Set.of(),""),ReplayObservation.observe(types,copy,Set.of(),""));
    }
    @Test public void typesNullUtf16AndAllFiveArraysAreObservedExactly() {
        Map<String,String> types=new TreeMap<>(Map.of("a","byte[]","b","short[]","c","char[]","d","int[]","e","long[]","text","java.lang.String","nil","int[]"));
        Map<String,Object> actual=new TreeMap<>();actual.put("a",new byte[]{-128,127});actual.put("b",new short[]{-32768,32767});actual.put("c",new char[]{0,65535});actual.put("d",new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE});actual.put("e",new long[]{Long.MIN_VALUE,Long.MAX_VALUE});actual.put("text",new String(new char[]{0,'"','\\',0xd800,0xd83d,0xde00}));actual.put("nil",null);
        ValueGraph g=ValueGraphCodec.fromRuntime(types,actual);assertEquals(ReplayContract.expected(g,Set.of(),"java.lang.ArithmeticException"),ReplayObservation.observe(types,actual,Set.of(),"java.lang.ArithmeticException"));
        actual.put("nil",new int[0]);assertNotEquals(ReplayContract.expected(g,Set.of(),""),ReplayObservation.observe(types,actual,Set.of(),""));
        actual.put("a",new int[]{1});try {ReplayObservation.observe(types,actual,Set.of(),"");fail("wrong runtime type accepted");}catch(IllegalArgumentException expected){assertEquals("OBSERVATION_ARRAY_TYPE",expected.getMessage());}
    }
}
