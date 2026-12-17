package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import jcat.driver.*;
import jcat.codec.ValueGraphCodec;
import org.junit.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class NullableStringConversionTest {
    @Test public void nullLiteralAndNullableViewsHaveIndependentJavaOracles() throws Exception {
        Path base=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("nullable-neighbors-"+UUID.randomUUID());
        Path source=base.resolve("project/src");Files.createDirectories(source);
        Files.writeString(source.resolve("Views.java"),"public class Views {"
            +"public static boolean local(String a,String b){String o=b;return a.equals(o);}"
            +"public static boolean ternary(String a,String b){String other=b==null?b:a;return a.equals(other);}"
            +"public static boolean literal(String a){String b=null;return a.equals(b);}"
            +"public static String returned(String b){return b;}"
            +"public static boolean boxed(Integer a,Integer b){Integer o=b;return a.equals(o);}} ");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));
        String shared=new String("\u0000\ud83d\ude00");Object[][] cases={{shared,null},{shared,shared},{shared,new String(shared)},{shared,"other"},{null,null},{null,shared}};
        int index=0;
        for(String name:List.of("local","ternary","literal","returned","boxed")) {
            String id=parsed.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
            Method m=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
            for(Object[] c:cases) {
                Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
                Object a=c[0],b=c[1];
                if(name.equals("boxed")){a=a==null?null:Integer.valueOf(42);b=b==null?null:Integer.valueOf(c[1].equals("other")?43:42);}
                for(int i=0;i<m.parameters.size();i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);roots.put(p.id,name.equals("returned")?b:i==0?a:b);}
                Map<String,ModelValue> input=new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,roots));
                Outcome outcome=PrimitiveExecution.run(m,input);
                boolean exceptional=!name.equals("returned") && a==null;
                assertEquals(exceptional?"java.lang.NullPointerException":"",outcome.exception);
                if(!exceptional && !name.equals("returned")) {
                    Object other=name.equals("literal")?null:name.equals("ternary")?b==null?b:a:b;
                    assertEquals(a.equals(other)?1:0,outcome.value.bits);
                }
                // One replay per shape exercises JDK runtime result plus exact exception.
                new JavaReplay().verify(m,new ConcolicExplorer.TestInput(input,outcome),source,base.resolve("original-"+index++));
            }
        }
    }
    @Test public void nullSeedCannotEraseStringDependencyForAliasedModel() throws Exception {
        Path base=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("nullable-string-"+UUID.randomUUID());
        Path source=base.resolve("project/src");Files.createDirectories(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static boolean f(String a,String b){return a.equals(b);}}");
        JdtFrontend.Result parsed=new JdtFrontend().parse(new ProjectEnvironment(base.resolve("project"),List.of(source),List.of()),base.resolve("snapshot"));
        String id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        Method m=new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
        ReferenceInputs pool=new ReferenceInputs(m);Map<String,ModelValue> seed=new TreeMap<>(pool.seed());
        seed.put(m.parameters.get(0).id,new ModelValue(Sort.REFERENCE,1));seed.put(m.parameters.get(1).id,new ModelValue(Sort.REFERENCE,0));
        Outcome before=PrimitiveExecution.run(m,seed);assertEquals(0,before.value.bits);
        List<Term> constraints=new ArrayList<>(pool.constraints());
        for(Parameter p:m.parameters)constraints.add(Terms.op("==",Sort.BOOL,Terms.variable(Sort.INT32,p.id),Terms.literal(Sort.INT32,1)));
        constraints.add(Terms.op("==",Sort.BOOL,before.value.term,Terms.literal(Sort.BOOL,1)));
        try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            Result result=solver.solve(constraints,5000);
            Files.writeString(base.resolve("constraints.smt2"),solver.constraintsEvidence());Files.writeString(base.resolve("model.txt"),solver.modelEvidence());
            assertEquals("null seed must preserve equals dependency under alias model",Status.SAT,result.status);
            Map<String,ModelValue> inputs=pool.decode(result.values);Outcome actual=PrimitiveExecution.run(m,inputs);assertEquals(1,actual.value.bits);
            new JavaReplay().verify(m,new ConcolicExplorer.TestInput(inputs,actual),source,base.resolve("java-original"));
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),base.resolve("snapshot"),base.resolve("snapshot/src"),base.resolve("instrumented"),ControlFlowGraph.Coverage.BRANCH);
            new JavaBranchReplay().verify(m,new ConcolicExplorer.TestInput(inputs,actual),plan,base.resolve("java-instrumented"),System.nanoTime()+30_000_000_000L);
        }
    }
}
