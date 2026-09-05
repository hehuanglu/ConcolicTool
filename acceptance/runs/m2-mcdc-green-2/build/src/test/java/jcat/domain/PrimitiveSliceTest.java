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

public class PrimitiveSliceTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path sourceRoot;
    private Method method(String source) throws Exception {
        return method(source,null);
    }
    private Method method(String source,String signature) throws Exception {
        Path project=temp.newFolder().toPath();sourceRoot=project.resolve("src/main/java");Files.createDirectories(sourceRoot);
        Files.writeString(sourceRoot.resolve("Sample.java"),source);
        JdtFrontend.Result frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(sourceRoot),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
        String id=frontend.index.methods.values().stream().filter(m -> m.name.equals("f") && (signature==null || m.signature().equals(signature))).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }
    private Z3Solver solver() throws Exception {return new Z3Solver(Paths.get(System.getProperty("jcat.native")));}
    private Exploration explore(Method method) throws Exception {
        int[] index={0};
        try(Z3Solver solver=solver()) {
            return new ConcolicExplorer().explore(method,solver,100,System.nanoTime()+60_000_000_000L,input ->
                new JavaReplay().verify(method,input,sourceRoot,temp.getRoot().toPath().resolve("replay-"+index[0]++)));
        }
    }
    @Test public void solverIntOverflowAndWrongSaturatingControl() throws Exception {
        Term x=Terms.variable(Sort.INT32,"x"), sum=Terms.op("+",Sort.INT32,x,Terms.literal(Sort.INT32,1));
        Term fixed=Terms.op("==",Sort.BOOL,x,Terms.literal(Sort.INT32,Integer.MAX_VALUE));
        try(Z3Solver solver=solver()) {
            assertEquals(Status.SAT,solver.solve(List.of(fixed,Terms.op("==",Sort.BOOL,sum,Terms.literal(Sort.INT32,Integer.MIN_VALUE))),5000).status);
            assertEquals(Status.UNSAT,solver.solve(List.of(fixed,Terms.op("==",Sort.BOOL,sum,Terms.literal(Sort.INT32,Integer.MAX_VALUE))),5000).status);
        }
    }
    @Test public void signedDivisionRemainderAndShiftMaskMatchJava() throws Exception {
        int[] numbers={Integer.MIN_VALUE,-17,-1,0,17,Integer.MAX_VALUE};
        try(Z3Solver solver=solver()) {
            for(int a:numbers)for(int b:new int[]{-1,1,3,32,33})for(String op:List.of("/","%","<<",">>",">>>")) {
                int expected=op.equals("/")?a/b:op.equals("%")?a%b:op.equals("<<")?a<<b:op.equals(">>")?a>>b:a>>>b;
                Term term=Terms.op(op,Sort.INT32,Terms.literal(Sort.INT32,a),Terms.literal(Sort.INT32,b));
                assertEquals(op+" "+a+" "+b,Status.UNSAT,solver.solve(List.of(Terms.op("!=",Sort.BOOL,term,Terms.literal(Sort.INT32,expected))),5000).status);
            }
        }
    }
    @Test public void emptyPathAndLifecycleStatuses() throws Exception {
        Z3Solver solver=solver();
        assertEquals(Status.SAT,solver.solve(List.of(),5000).status);
        assertEquals(Status.UNSAT,solver.solve(List.of(Terms.literal(Sort.BOOL,0)),5000).status);
        assertEquals(Status.ERROR,solver.solve(List.of(Terms.literal(Sort.INT32,0)),5000).status);
        solver.cancel();assertEquals(Status.UNKNOWN,solver.solve(List.of(),5000).status);
        solver.close();solver.close();assertEquals(Status.ERROR,solver.solve(List.of(),5000).status);
    }
    @Test public void primitiveBranchesReplayOnOriginalJava() throws Exception {
        Method method=method("public class Sample {public static int f(int x,boolean enabled){if(!enabled)return 0; return x>10?1:-1;}}");
        Exploration result=explore(method);
        Set<Integer> results=new HashSet<>();result.tests.forEach(t -> results.add(Math.toIntExact(t.outcome.value.bits)));
        assertEquals(Set.of(0,1,-1),results);assertFalse(result.partial);
    }
    @Test public void overflowingBranchIsFoundAndReplayed() throws Exception {
        Method method=method("public class Sample {public static int f(int x){int y=x+1;return y<x?1:0;}}");
        Exploration result=explore(method);
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.value.bits==1));
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.value.bits==0));
        assertFalse(result.partial);
    }
    @Test public void logicalAssignmentShortCircuitsDivision() throws Exception {
        Method method=method("public class Sample {public static boolean f(int x,int y){boolean accepted=x!=0&&(10/x)>y;return accepted;}}");
        Exploration result=explore(method);
        assertTrue(result.tests.stream().allMatch(t -> t.outcome.exception.isEmpty()));
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.value.bits==1));
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.value.bits==0));
        assertFalse(result.partial);
    }
    @Test public void ternaryNegationAndMinValue() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return x>0?x:-x;}}");
        Map<String,ModelValue> inputs=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,Integer.MIN_VALUE));
        Outcome outcome=PrimitiveExecution.run(method,inputs);assertEquals(Integer.MIN_VALUE,outcome.value.bits);
        new JavaReplay().verify(method,new TestInput(inputs,outcome),sourceRoot,temp.getRoot().toPath().resolve("min-replay"));
        assertFalse(explore(method).partial);
    }
    @Test public void compoundAssignmentReadsLhsBeforeRhsEffects() throws Exception {
        Method method=method("public class Sample {public static int f(int x){int before=x++; x+=(x=3); return before*100+x;}}");
        for(int seed:new int[]{0,2,Integer.MAX_VALUE,Integer.MIN_VALUE}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed));
            Outcome outcome=PrimitiveExecution.run(method,input);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("effects-"+seed));
        }
    }
    @Test public void zeroDivisionIsTargetExceptionNotInternalSuccess() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return 10/x;}}");
        Exploration result=explore(method);
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.exception.equals("java.lang.ArithmeticException")));
        assertTrue(result.tests.stream().anyMatch(t -> t.outcome.exception.isEmpty()));
    }
    @Test public void wrongExpectedOutputFailsRealJavaReplay() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return x+1;}}");
        Map<String,ModelValue> inputs=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,0));
        Outcome actual=PrimitiveExecution.run(method,inputs);
        Outcome wrong=new Outcome(new Value(Sort.INT32,99,actual.value.term),"",actual.decisions,actual.visited);
        jcat.reporting.RunReport report=new jcat.reporting.RunReport("Sample#f(I)I");report.startInput(0,-1,"VALUE");
        try {new JavaReplay().verify(method,new TestInput(inputs,wrong),sourceRoot,temp.getRoot().toPath().resolve("negative-replay"),System.nanoTime()+30_000_000_000L,report::stage);fail();}
        catch(java.io.IOException expected){report.failed(expected);assertTrue(expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
        assertTrue(report.json().contains("\"compile\":\"PASS\""));
        assertTrue(report.json().contains("\"replay\":\"FAIL\""));assertTrue(report.json().contains("\"oracle\":\"FAIL\""));
    }
    @Test public void unsupportedDoubleAndLoopAreNotApproximated() throws Exception {
        for(String source:List.of("public class Sample {public static double f(double x){return x+1;}}", "public class Sample {public static int f(int x){while(x>0)x--;return x;}}")) {
            try {method(source);fail();}catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("UNSUPPORTED_M2"));}
        }
    }
    @Test public void pathLimitReportsPartial() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return x>0?1:0;}}");
        try(Z3Solver solver=solver()) {
            Exploration result=new ConcolicExplorer().explore(method,solver,1,System.nanoTime()+10_000_000_000L,input -> {});
            assertTrue(result.partial);assertEquals(1,result.tests.size());
        }
    }
    @Test public void explicitNarrowingCastsMatchOriginalJava() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return (byte)x + (short)x + (char)x;}}");
        for(int seed:new int[]{Integer.MIN_VALUE,-65537,-32769,-129,-1,0,127,128,32768,65535,Integer.MAX_VALUE}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed));
            Outcome outcome=PrimitiveExecution.run(method,input);
            assertEquals((byte)seed+(short)seed+(char)seed,outcome.value.bits);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("casts-"+seed));
        }
    }
    @Test public void nestedCastsAndSideEffectsAreEvaluatedOnce() throws Exception {
        Method method=method("public class Sample {public static int f(int x){int y=(int)(char)(byte)x++; return y+x;}}");
        for(int seed:new int[]{127,128,-1,Integer.MAX_VALUE}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed));
            Outcome outcome=PrimitiveExecution.run(method,input);
            assertEquals((int)(char)(byte)seed+(seed+1),outcome.value.bits);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("nested-"+seed));
        }
    }
    @Test public void castBranchIsSolvedAndReplayed() throws Exception {
        Method method=method("public class Sample {public static int f(int x){return (byte)x<0?1:0;}}");
        Exploration result=explore(method);
        assertEquals(Set.of(0,1),new HashSet<Integer>(){{result.tests.forEach(t -> add(Math.toIntExact(t.outcome.value.bits)));}});
        assertFalse(result.partial);
    }
    @Test public void narrowingSolverMatchesJavaAndRejectsWrongSign() throws Exception {
        try(Z3Solver solver=solver()) {
            for(int seed:new int[]{Integer.MIN_VALUE,-65537,-32769,-129,-1,0,127,128,32768,65535,Integer.MAX_VALUE}) {
                for(String kind:List.of("byte","short","char")) {
                    int expected=kind.equals("byte")?(byte)seed:kind.equals("short")?(short)seed:(char)seed;
                    Term cast=Terms.op("cast:"+kind,Sort.INT32,Terms.literal(Sort.INT32,seed));
                    assertEquals(kind+" "+seed,Status.UNSAT,solver.solve(List.of(Terms.op("!=",Sort.BOOL,cast,Terms.literal(Sort.INT32,expected))),5000).status);
                }
            }
            Term cast=Terms.op("cast:byte",Sort.INT32,Terms.literal(Sort.INT32,128));
            assertEquals(Status.UNSAT,solver.solve(List.of(Terms.op("==",Sort.BOOL,cast,Terms.literal(Sort.INT32,128))),5000).status);
            Term unsigned=Terms.op("cast:char",Sort.INT32,Terms.literal(Sort.INT32,-1));
            assertEquals(Status.UNSAT,solver.solve(List.of(Terms.op("==",Sort.BOOL,unsigned,Terms.literal(Sort.INT32,-1))),5000).status);
        }
    }
    @Test public void floatCastsRemainExplicitlyUnsupported() throws Exception {
        for(String source:List.of("public class Sample {public static int f(int x){return (int)(float)x;}}")) {
            try {method(source);fail();}catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("UNSUPPORTED_M2"));}
        }
    }
    @Test public void narrowLocalsWrapAndPromoteWithSideEffects() throws Exception {
        Method method=method("public class Sample {public static int f(int x){byte b=(byte)x; short s=(short)x; char c=(char)x; int old=b++; int pre=++s; c--; b+=(b=3); return old*100000+pre*100+b+c;}}");
        for(int seed:new int[]{127,128,32767,65535,-1,0}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed));
            Outcome outcome=PrimitiveExecution.run(method,input);
            byte b=(byte)seed; short s=(short)seed; char c=(char)seed;
            int old=b++; int pre=++s; c--; b+=(b=3);
            assertEquals(old*100000+pre*100+b+c,outcome.value.bits);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("storage-"+seed));
        }
    }
    @Test public void narrowParametersReturnsAndOverloadReplay() throws Exception {
        Method method=method("public class Sample {public static byte f(byte x){return ++x;} public static int f(int x){return 999;}}","Sample#f(B)B");
        // Pick the byte overload explicitly; method() selection is not an overload oracle.
        assertEquals("byte overload",1,method.parameters.size());
        for(int seed:new int[]{-128,0,127}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed));
            Outcome outcome=PrimitiveExecution.run(method,input);assertEquals((byte)(seed+1),outcome.value.bits);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("byte-param-"+seed));
        }
    }
    @Test public void narrowParameterSolverCannotEscapeJavaRange() throws Exception {
        Method method=method("public class Sample {public static int f(byte x){if(x>127)return 9; return ++x<0?1:0;}}");
        Exploration result=explore(method);
        Set<Integer> outcomes=new HashSet<>();
        result.tests.forEach(t -> {long x=t.inputs.get(method.parameters.get(0).id).bits; assertTrue(x>=-128&&x<=127);outcomes.add(Math.toIntExact(t.outcome.value.bits));});
        assertEquals(Set.of(0,1),outcomes);assertFalse(result.partial);
    }
    @Test public void shortCharBoundariesAndShortCircuitReplay() throws Exception {
        Method method=method("public class Sample {public static char f(short x,char c){boolean skip=x!=0 && ++c>0; if(skip)c+=x; return c;}}");
        for(int[] seed:new int[][]{{0,65535},{1,65535},{-32768,32768},{32767,0}}) {
            Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,seed[0]),method.parameters.get(1).id,new ModelValue(Sort.INT32,seed[1]));
            Outcome outcome=PrimitiveExecution.run(method,input);
            new JavaReplay().verify(method,new TestInput(input,outcome),sourceRoot,temp.getRoot().toPath().resolve("char-param-"+seed[0]));
        }
    }
    @Test public void outOfRangeTypedInputIsRejectedNotSilentlyTruncated() throws Exception {
        Method method=method("public class Sample {public static byte f(byte x){return x;}}");
        Map<String,ModelValue> input=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,128));
        try {PrimitiveExecution.run(method,input);fail();}catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("INVALID_INPUT"));}
        try {JavaReplay.literal(method.parameters.get(0),input.get(method.parameters.get(0).id));fail();}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("INVALID_TYPED_MODEL_VALUE"));}
    }
}
