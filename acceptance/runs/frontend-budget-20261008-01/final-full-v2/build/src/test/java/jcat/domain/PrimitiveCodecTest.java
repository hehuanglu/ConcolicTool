package jcat.domain;

import jcat.domain.SolverContract.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public class PrimitiveCodecTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Object call(String name,Class<?>[] types,Object... args) throws Exception {
        try {return Class.forName("jcat.codec.PrimitiveCodec").getMethod(name,types).invoke(null,args);}
        catch(InvocationTargetException failure) {throw (Exception)failure.getCause();}
    }
    private ModelValue value(JavaPrimitive type,long bits) {return new ModelValue(type.sort,bits);}
    private String json(JavaPrimitive type,long bits) throws Exception {
        return (String)call("encodeJson",new Class<?>[]{JavaPrimitive.class,ModelValue.class},type,value(type,bits));
    }
    private void decoded(String json,JavaPrimitive expected,long bits) throws Exception {
        Object decoded=call("decodeJson",new Class<?>[]{String.class},json);
        assertEquals(expected,decoded.getClass().getField("type").get(decoded));
        ModelValue value=(ModelValue)decoded.getClass().getField("value").get(decoded);
        assertEquals(expected.sort,value.sort);assertEquals(bits,value.bits);
    }
    private long[] samples(JavaPrimitive type) {
        return type==JavaPrimitive.BOOLEAN?new long[]{0,1}:
            type==JavaPrimitive.CHAR?new long[]{0,1,32768,55296,65535}:
            new long[]{type.min,-1,0,1,type.max};
    }
    @Test public void runtimeAndJsonPreserveDeclaredTypesAndAllBoundaryBits() throws Exception {
        int count=0;
        for(JavaPrimitive type:JavaPrimitive.values())for(long bits:samples(type)) {
            Object runtime=call("encodeRuntime",new Class<?>[]{JavaPrimitive.class,ModelValue.class},type,value(type,bits));
            ModelValue back=(ModelValue)call("decodeRuntime",new Class<?>[]{JavaPrimitive.class,Object.class},type,runtime);
            assertEquals(type.sort,back.sort);assertEquals(bits,back.bits);
            decoded(json(type,bits),type,bits);count++;
        }
        System.out.println("TYPED_RUNTIME_JSON_BOUNDARY_VALUES="+count);
    }
    @Test public void emittedJavaCompilesAndDecodesTheActualRuntimeValues() throws Exception {
        Path out=temp.newFolder().toPath();StringBuilder body=new StringBuilder("public class CodecOracle {public static void main(String[] args){");
        List<String> expected=new ArrayList<>();
        for(JavaPrimitive type:JavaPrimitive.values())for(long bits:samples(type)) {
            String literal=(String)call("javaLiteral",new Class<?>[]{JavaPrimitive.class,ModelValue.class},type,value(type,bits));
            String prefix="{\"schemaVersion\":1,\"type\":\""+type.keyword+"\",\"bits\":\"";
            String runtime=type==JavaPrimitive.BOOLEAN?"(("+literal+")?1L:0L)":"((long)("+literal+"))";
            body.append("System.out.println(\"").append(prefix.replace("\"","\\\"")).append("\"+").append(runtime).append("+\"\\\"}\");");
            expected.add(json(type,bits));
        }
        body.append("}}");Files.writeString(out.resolve("CodecOracle.java"),body.toString());
        Process compile=new ProcessBuilder("javac","--release","11","-proc:none","-d",out.toString(),out.resolve("CodecOracle.java").toString())
            .redirectError(out.resolve("compile-error.txt").toFile()).start();
        try {assertTrue(compile.waitFor(15,TimeUnit.SECONDS));assertEquals(Files.readString(out.resolve("compile-error.txt")),0,compile.exitValue());}
        finally {compile.destroyForcibly();}
        Process replay=new ProcessBuilder("java","-cp",out.toString(),"CodecOracle")
            .redirectOutput(out.resolve("actual.txt").toFile()).redirectError(out.resolve("replay-error.txt").toFile()).start();
        try {assertTrue(replay.waitFor(15,TimeUnit.SECONDS));assertEquals(0,replay.exitValue());}
        finally {replay.destroyForcibly();}
        List<String> actual=Files.readAllLines(out.resolve("actual.txt"));assertEquals(expected,actual);
        for(String line:actual)call("decodeJson",new Class<?>[]{String.class},line);
        System.out.println("TYPED_JAVA_COMPILE_RUNTIME_JSON_VALUES="+actual.size());
    }
    @Test public void missingUnsupportedMalformedAndWrongBoxedValuesAreExplicitErrors() throws Exception {
        for(String invalid:List.of("null","{}","{\"schemaVersion\":2,\"type\":\"int\",\"bits\":\"0\"}",
                "{\"schemaVersion\":1,\"type\":\"int\",\"bits\":\"2147483648\"}",
                "{\"schemaVersion\":1,\"type\":\"boolean\",\"bits\":\"2\"}",
                "{\"schemaVersion\":1,\"type\":\"long\",\"bits\":\"9223372036854775808\"}",
                "{\"schemaVersion\":1,\"type\":\"double\",\"bits\":\"0\"}",
                "{\"schemaVersion\":1,\"type\":\"int\",\"bits\":\"0\",\"bits\":\"1\"}")) {
            try {call("decodeJson",new Class<?>[]{String.class},invalid);fail(invalid);}
            catch(IllegalArgumentException expected) {assertFalse(expected.getMessage().isEmpty());}
        }
        for(Object wrong:Arrays.asList(null,Long.valueOf(1),"1")) {
            try {call("decodeRuntime",new Class<?>[]{JavaPrimitive.class,Object.class},JavaPrimitive.INT,wrong);fail();}
            catch(IllegalArgumentException expected) {assertFalse(expected.getMessage().isEmpty());}
        }
        try {call("encodeJson",new Class<?>[]{JavaPrimitive.class,ModelValue.class},JavaPrimitive.INT,null);fail();}
        catch(IllegalArgumentException expected) {assertEquals("MISSING_PRIMITIVE_VALUE",expected.getMessage());}
    }
}
