package jcat.domain;

import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public class NumericCompositionTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void mixedWidthNarrowingMaskedShiftAndDivisionComposeAgainstOriginalJava() throws Exception {
        Path root=temp.newFolder().toPath(),src=root.resolve("src");Files.createDirectory(src);
        String body="byte b=(byte)x;short s=(short)(y>>>distance);char c=(char)(x+y);long r=((long)b+s+c)^(y>>distance);r+=x/(distance==0?1:distance);return r;";
        Files.writeString(src.resolve("NumericCompositions.java"),"public class NumericCompositions {public static long mixed(int x,long y,int distance){"+body+"}}");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(src),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.usable());
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("mixed")).findFirst().get().bindingId;
        Method method=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        List<Map<String,ModelValue>> inputs=new ArrayList<>();StringBuilder driver=new StringBuilder("public class Oracle {public static void main(String[] args){");
        for(int x:new int[]{Integer.MIN_VALUE,-129,-1,0,128,Integer.MAX_VALUE})
            for(long y:new long[]{Long.MIN_VALUE,-65537,-1,0,65536,Long.MAX_VALUE})
                for(int d:new int[]{-65,-1,0,1,32,64}) {
                    inputs.add(Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x),
                        method.parameters.get(1).id,new ModelValue(Sort.INT64,y),method.parameters.get(2).id,new ModelValue(Sort.INT32,d)));
                    driver.append("System.out.println(NumericCompositions.mixed(").append(x).append(',').append(y).append("L,").append(d).append("));");
                }
        driver.append("}}");Files.writeString(root.resolve("Oracle.java"),driver.toString());
        Process compile=new ProcessBuilder("javac","--release","11","-proc:none","-d",root.resolve("classes").toString(),
            src.resolve("NumericCompositions.java").toString(),root.resolve("Oracle.java").toString())
            .redirectError(root.resolve("compile-error.txt").toFile()).start();
        try {assertTrue(compile.waitFor(15,TimeUnit.SECONDS));assertEquals(Files.readString(root.resolve("compile-error.txt")),0,compile.exitValue());}
        finally {compile.destroyForcibly();}
        Process oracle=new ProcessBuilder("java","-cp",root.resolve("classes").toString(),"Oracle")
            .redirectOutput(root.resolve("actual.txt").toFile()).start();
        try {assertTrue(oracle.waitFor(15,TimeUnit.SECONDS));assertEquals(0,oracle.exitValue());}
        finally {oracle.destroyForcibly();}
        List<String> actual=Files.readAllLines(root.resolve("actual.txt"));assertEquals(inputs.size(),actual.size());
        try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            for(int i=0;i<inputs.size();i++) {
                Map<String,ModelValue> input=inputs.get(i);long expected=Long.parseLong(actual.get(i));
                List<Term> fixed=new ArrayList<>();
                input.forEach((key,value)->fixed.add(Terms.op("==",Sort.BOOL,Terms.variable(value.sort,key),Terms.literal(value.sort,value.bits))));
                for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
                    PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,ControlFlowGraph.build(method,mode),input);
                    assertFalse(outcome.partial);assertEquals("",outcome.exception);assertEquals(expected,outcome.value.bits);
                    List<Term> mismatch=new ArrayList<>(fixed);
                    mismatch.add(Terms.op("!=",Sort.BOOL,outcome.value.term,Terms.literal(Sort.INT64,expected)));
                    assertEquals(Status.UNSAT,solver.solve(mismatch,5000).status);
                    if(i==0) {
                        mismatch.set(mismatch.size()-1,Terms.op("!=",Sort.BOOL,outcome.value.term,Terms.literal(Sort.INT64,expected+1)));
                        assertEquals("Wrong numeric oracle must be detected",Status.SAT,solver.solve(mismatch,5000).status);
                    }
                }
            }
        }
        System.out.println("ORIGINAL_JAVA_NUMERIC_COMPOSITIONS=216;CFG_MODES=2;NEGATIVE_CONTROLS=2");
    }
}
