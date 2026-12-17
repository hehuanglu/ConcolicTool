package jcat.domain;

import jcat.codec.*;
import jcat.domain.ValueGraph.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public class ValueGraphCodecTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private ValueGraph fixture() {
        Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
        List<Integer> list=new ArrayList<>(Arrays.asList(Integer.MIN_VALUE,null,Integer.MAX_VALUE));
        types.put("a","java.util.List<java.lang.Integer>");roots.put("a",list);
        types.put("alias","java.util.List<java.lang.Integer>");roots.put("alias",list);
        types.put("b","java.util.List<java.lang.Integer>");roots.put("b",new ArrayList<>(list));
        types.put("empty","java.util.List<java.lang.Integer>");roots.put("empty",new ArrayList<Integer>());
        types.put("nil","java.util.List<java.lang.Integer>");roots.put("nil",null);
        String text=new String(new char[]{0,'"','\\',0xd83d,0xde00,0xd800});
        types.put("text","java.lang.String");roots.put("text",text);
        types.put("textAlias","java.lang.String");roots.put("textAlias",text);
        types.put("textEqualDistinct","java.lang.String");roots.put("textEqualDistinct",new String(text.toCharArray()));
        types.put("$outcome","java.lang.String");roots.put("$outcome",new String(text.substring(1,3).toCharArray()));
        types.put("bytes","byte[]");roots.put("bytes",new byte[]{Byte.MIN_VALUE,0,Byte.MAX_VALUE});
        types.put("shorts","short[]");roots.put("shorts",new short[]{Short.MIN_VALUE,Short.MAX_VALUE});
        types.put("chars","char[]");roots.put("chars",new char[]{0,0xd800,0xffff});
        int[] ints=new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE};
        types.put("ints","int[]");roots.put("ints",ints);
        types.put("intsAlias","int[]");roots.put("intsAlias",ints);
        types.put("intsEqualDistinct","int[]");roots.put("intsEqualDistinct",ints.clone());
        types.put("longs","long[]");roots.put("longs",new long[]{Long.MIN_VALUE,Long.MAX_VALUE});
        types.put("flag","boolean");roots.put("flag",true);
        return ValueGraphCodec.fromRuntime(types,roots);
    }
    @Test public void jsonAndRuntimePreserveContentTypesNullAndAlias() {
        ValueGraph g=fixture();String json=ValueGraphJson.encode(g);
        assertFalse(json.contains("[I@"));assertTrue(json.contains("-9223372036854775808"));
        ValueGraph decoded=ValueGraphJson.decode(json);
        Map<String,Object> values=ValueGraphCodec.runtime(decoded);
        assertSame(values.get("a"),values.get("alias"));assertNotSame(values.get("a"),values.get("b"));
        assertEquals(Arrays.asList(Integer.MIN_VALUE,null,Integer.MAX_VALUE),values.get("a"));
        assertEquals(Collections.emptyList(),values.get("empty"));assertNull(values.get("nil"));
        assertEquals(new String(new char[]{0,'"','\\',0xd83d,0xde00,0xd800}),values.get("text"));
        assertSame(values.get("text"),values.get("textAlias"));
        assertNotSame(values.get("text"),values.get("textEqualDistinct"));
        assertEquals(values.get("text"),values.get("textEqualDistinct"));
        assertEquals("\"\\",values.get("$outcome"));
        assertSame(values.get("ints"),values.get("intsAlias"));
        assertNotSame(values.get("ints"),values.get("intsEqualDistinct"));
        assertArrayEquals(new long[]{Long.MIN_VALUE,Long.MAX_VALUE},(long[])values.get("longs"));
        assertArrayEquals(new char[]{0,0xd800,0xffff},(char[])values.get("chars"));
        Map<String,String> types=new TreeMap<>();g.roots.forEach((name,v)->types.put(name,v.type));
        assertEquals(json,ValueGraphJson.encode(ValueGraphCodec.fromRuntime(types,values)));
        ((List<Integer>)values.get("a")).set(0,7);
        assertEquals(Integer.valueOf(7),((List<?>)values.get("alias")).get(0));
        assertEquals(Integer.valueOf(Integer.MIN_VALUE),((List<?>)values.get("b")).get(0));
        assertEquals(Integer.MIN_VALUE,g.node(g.roots.get("a")).elements.get(0).bits);
    }
    @Test public void emittedSourceCompilesAndDecodesActualValuesWithIdentity() throws Exception {
        ValueGraph g=fixture();ValueGraphCodec.Source source=ValueGraphCodec.source(g);
        StringBuilder body=new StringBuilder("import java.util.*;import jcat.codec.*;public class GraphReplay {public static void main(String[] args){");
        body.append(source.declarations).append("Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();");
        g.roots.forEach((name,v)->body.append("types.put(\"").append(name).append("\",\"").append(v.type).append("\");values.put(\"")
            .append(name).append("\",").append(source.roots.get(name)).append(");"));
        body.append("if(values.get(\"a\")!=values.get(\"alias\") || values.get(\"a\")==values.get(\"b\")"
            + " || values.get(\"text\")!=values.get(\"textAlias\") || values.get(\"text\")==values.get(\"textEqualDistinct\")"
            + " || values.get(\"ints\")!=values.get(\"intsAlias\") || values.get(\"ints\")==values.get(\"intsEqualDistinct\"))throw new AssertionError(\"IDENTITY\");")
            .append("System.out.println(ValueGraphJson.encode(ValueGraphCodec.fromRuntime(types,values)));}}");
        Path out=temp.newFolder().toPath(),src=out.resolve("GraphReplay.java");Files.writeString(src,body.toString());
        String cp=ValueGraphCodec.class.getProtectionDomain().getCodeSource().getLocation().getPath();
        run(out,"compile",List.of("javac","--release","11","-proc:none","-cp",cp,"-d",out.toString(),src.toString()));
        run(out,"replay",List.of("java","-cp",out+java.io.File.pathSeparator+cp,"GraphReplay"));
        String actual=Files.readString(out.resolve("replay-out.txt")).strip();
        assertEquals(ValueGraphJson.encode(g),actual);ValueGraphJson.decode(actual);
    }
    private void run(Path out,String name,List<String> argv) throws Exception {
        Process p=new ProcessBuilder(argv).redirectOutput(out.resolve(name+"-out.txt").toFile())
            .redirectError(out.resolve(name+"-err.txt").toFile()).start();
        try {assertTrue(p.waitFor(20,TimeUnit.SECONDS));assertEquals(Files.readString(out.resolve(name+"-err.txt")),0,p.exitValue());}
        finally {p.destroyForcibly();}
    }
    private void invalid(Runnable action) {
        try {action.run();fail("invalid graph accepted");}
        catch(IllegalArgumentException expected){assertFalse(expected.getMessage().isEmpty());}
    }
    @Test public void malformedWrongTypeAndOutOfDomainAreExplicitErrors() {
        String json=ValueGraphJson.encode(fixture());
        invalid(()->ValueGraphJson.decode(json.replace("\"schemaVersion\":1","\"schemaVersion\":2")));
        invalid(()->ValueGraphJson.decode(json.replace("\"kind\":\"NULL\"","\"kind\":\"UNRESOLVED\"")));
        invalid(()->ValueGraphJson.decode(json.replace("-9223372036854775808","-9223372036854775809")));
        invalid(()->ValueGraphJson.decode(json+"x"));
        invalid(()->ValueGraphJson.decode(json.replace("\"bits\":\"1\"","\"bits\":\"01\"")));
        invalid(()->new ValueGraph(Map.of("x",Value.ref("int[]","missing")),Map.of()));
        invalid(()->new ValueGraph(Map.of("x",Value.ref("int[]","r0")),Map.of("r0",Node.string(""))));
        invalid(()->new ValueGraph(Map.of("x",Value.nil("int[]")),Map.of("r0",Node.array(JavaPrimitive.INT,List.of()))));
        invalid(()->Node.array(JavaPrimitive.INT,List.of(Value.primitive(JavaPrimitive.LONG,1))));
        invalid(()->Node.integers(List.of(Value.nil("int[]"))));
        invalid(()->Node.string("12345678901234567"));
        invalid(()->Node.integers(Collections.nCopies(9,Value.primitive(JavaPrimitive.INT,0))));
        invalid(()->ValueGraphCodec.fromRuntime(Map.of("x","int[]"),Map.of("x",new long[0])));
        invalid(()->ValueGraphCodec.fromRuntime(Map.of("x","java.util.List<java.lang.Integer>"),Map.of("x",List.of(1L))));
    }
}
