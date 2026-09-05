package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import jcat.driver.JavaReplay;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class LongSliceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path sourceRoot;
    private int replayId;
    private Method method(String declaration) throws Exception {
        Path project=temp.newFolder().toPath();sourceRoot=project.resolve("src/main/java");Files.createDirectories(sourceRoot);
        Files.writeString(sourceRoot.resolve("Sample.java"),"public class Sample {"+declaration+"}");
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(sourceRoot),List.of()),project.resolve("snapshot"));
        assertTrue(f.index.usable());
        String id=f.index.methods.values().stream().filter(m -> m.name.equals("f")).findFirst().get().bindingId;
        return new PrimitiveLowerer(f.registry).lower(f.index.methodSources.get(id));
    }
    private Outcome replay(Method method,long... values) throws Exception {
        Map<String,ModelValue> inputs=new HashMap<>();
        for(int i=0;i<values.length;i++)inputs.put(method.parameters.get(i).id,new ModelValue(method.parameters.get(i).sort,values[i]));
        Outcome outcome=PrimitiveExecution.run(method,inputs);
        new JavaReplay().verify(method,new TestInput(inputs,outcome),sourceRoot,temp.getRoot().toPath().resolve("replay-"+replayId++));
        return outcome;
    }
    private Z3Solver solver() throws Exception {return new Z3Solver(Paths.get(System.getProperty("jcat.native")));}
    private Term number(long value) {return new Term("const:"+value,Sort.INT64,List.of());}
    @Test public void longValuesAndOverflowReplayWithoutTruncation() throws Exception {
        Method m=method("public static long f(long x){return ++x;}");
        for(long x:new long[]{Long.MIN_VALUE,-1,0,2147483648L,Long.MAX_VALUE})assertEquals(x+1,replay(m,x).value.bits);
    }
    @Test public void mixedArithmeticMustOverflowIntBeforeLongPromotion() throws Exception {
        Method m=method("public static long f(int x,long y){return x+1+y;}");
        assertEquals(-2147483648L,replay(m,Integer.MAX_VALUE,0).value.bits);
        assertEquals(2147483648L,replay(m,-1,2147483648L).value.bits);
    }
    @Test public void mixedTernaryAndCompoundAssignmentReplay() throws Exception {
        Method m=method("public static long f(int x,long y){int z=x; z/=y; long r=x>0?x:y; return (r<<32)+z;}");
        replay(m,Integer.MIN_VALUE,-1);replay(m,2,2147483648L);
        assertEquals("java.lang.ArithmeticException",replay(m,1,0).exception);
    }
    @Test public void castsAndLongLiteralMinValueReplay() throws Exception {
        Method m=method("public static long f(long x){return (long)(int)x+(byte)x+(short)x+(char)x+(-9223372036854775808L);}");
        for(long x:new long[]{Long.MIN_VALUE,-1,0,4294967295L,Long.MAX_VALUE})replay(m,x);
    }
    @Test public void shiftWidthComesFromLeftOperand() throws Exception {
        Method m=method("public static long f(int x,long y){return (x>>>y)+(y>>>x);}");
        for(long[] pair:new long[][]{{-1,32},{-1,64},{33,Long.MIN_VALUE},{-1,-1}})replay(m,pair[0],pair[1]);
    }
    @Test public void solverLongDivisionRemainderAndShiftsMatchJava() throws Exception {
        try(Z3Solver solver=solver()) {
            for(long a:new long[]{Long.MIN_VALUE,-17,-1,0,17,Long.MAX_VALUE})for(long b:new long[]{-1,1,3,64,65})for(String op:List.of("/","%","<<",">>",">>>")) {
                long expected=op.equals("/")?a/b:op.equals("%")?a%b:op.equals("<<")?a<<b:op.equals(">>")?a>>b:a>>>b;
                Term value=Terms.op(op,Sort.INT64,number(a),number(b));
                assertEquals(op+" "+a+" "+b,Status.UNSAT,solver.solve(List.of(Terms.op("!=",Sort.BOOL,value,number(expected))),5000).status);
            }
            Term x=Terms.variable(Sort.INT64,"x");
            Result result=solver.solve(List.of(Terms.op("==",Sort.BOOL,x,number(Long.MIN_VALUE))),5000);
            assertEquals(Status.SAT,result.status);assertEquals(Long.MIN_VALUE,result.values.get("x").bits);
            Term sum=Terms.op("+",Sort.INT64,number(Long.MAX_VALUE),number(1));
            assertEquals(Status.UNSAT,solver.solve(List.of(Terms.op("==",Sort.BOOL,sum,number(Long.MAX_VALUE))),5000).status);
        }
    }
    @Test public void solverFindsLongOverflowWitnessAndJavaReplaysIt() throws Exception {
        Method m=method("public static boolean f(long x){return x+1<x;}");
        try(Z3Solver solver=solver()) {
            Exploration result=new ConcolicExplorer().explore(m,solver,100,System.nanoTime()+60_000_000_000L,input ->
                new JavaReplay().verify(m,input,sourceRoot,temp.getRoot().toPath().resolve("branch-"+replayId++)));
            assertTrue(result.tests.stream().anyMatch(t -> t.inputs.get(m.parameters.get(0).id).bits==Long.MAX_VALUE));
            assertTrue(result.tests.stream().anyMatch(t -> t.outcome.value.bits==0));assertFalse(result.partial);
        }
    }
    @Test public void symbolicMixedPromotionPreservesIntOverflow() throws Exception {
        Method m=method("public static long f(int x,long y){return x+1+y;}");
        Map<String,ModelValue> inputs=Map.of(m.parameters.get(0).id,new ModelValue(Sort.INT32,Integer.MAX_VALUE),m.parameters.get(1).id,new ModelValue(Sort.INT64,0));
        Outcome outcome=PrimitiveExecution.run(m,inputs);
        try(Z3Solver solver=solver()) {
            List<Term> constraints=List.of(
                Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,m.parameters.get(0).id),Terms.literal(Sort.INT32,Integer.MAX_VALUE)),
                Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT64,m.parameters.get(1).id),number(0)),
                Terms.op("!=",Sort.BOOL,outcome.value.term,number(-2147483648L)));
            assertEquals(Status.UNSAT,solver.solve(constraints,5000).status);
        }
    }
}
