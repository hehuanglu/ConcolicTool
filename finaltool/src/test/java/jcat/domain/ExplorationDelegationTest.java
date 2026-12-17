package jcat.domain;

import java.lang.reflect.Modifier;
import java.util.*;
import jcat.domain.ConcolicExplorer.*;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.SolverContract.*;
import jcat.domain.exploration.*;
import jcat.domain.exploration.algorithms.PrefixNegationExplorer;
import org.junit.Test;
import static org.junit.Assert.*;

public class ExplorationDelegationTest {
    @Test public void defaultsAndRegistrationAreScopedAndImmutable() {
        ExplorationAlgorithms first=ExplorationAlgorithms.defaults(),second=ExplorationAlgorithms.defaults();
        assertEquals(Set.of("prefix-negation","legacy-coverage-directed"),first.ids());
        assertTrue(first.select("prefix-negation") instanceof PrefixNegationExplorer);
        assertNotSame(first.select("prefix-negation"),second.select("prefix-negation"));
        ExplorationAlgorithm custom=(m,g,s,p,d,r,b,f)->f.exploration(List.of(),List.of("custom"),List.of(),false);
        ExplorationAlgorithms extended=first.register("custom",custom);
        assertSame(custom,extended.select("custom"));assertEquals(Set.of("prefix-negation","legacy-coverage-directed"),first.ids());
        try {extended.ids().remove("custom");fail();}catch(UnsupportedOperationException expected){}
        try {extended.register("custom",custom);fail();}catch(IllegalArgumentException expected){}
        try {first.select("custom");fail();}catch(IllegalArgumentException expected){}
        try {first.register(" ",custom);fail();}catch(IllegalArgumentException expected){}
        try {first.register("null",null);fail();}catch(NullPointerException expected){}
        try {new ConcolicExplorer(first,"missing");fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void allOverloadsDelegateExactArgumentsAndReturnIdentity() throws Exception {
        Method method=ExplorationPreservationTest.method(false);
        ControlFlowGraph graph=ControlFlowGraph.build(method,ControlFlowGraph.Coverage.MCDC);
        SolverContract solver=new ExplorationPreservationTest.Scripted(new ArrayList<>(),Status.UNSAT);
        ReplayCheck replay=input->{};BoundedCheck bounded=input->{};
        List<Exploration> outputs=new ArrayList<>();int[] calls={0};
        ExplorationAlgorithm custom=(m,g,s,p,d,r,b,f)->{
            assertSame(method,m);assertSame(solver,s);assertEquals(7,p);assertEquals(1234,d);assertSame(replay,r);
            int call=calls[0]++;if(call>0)assertSame(graph,g);
            if(call==2)assertSame(bounded,b);else {assertNotNull(b);b.record(null);}
            Exploration output=f.exploration(List.of(),List.of("selected"),List.of(),true);outputs.add(output);return output;
        };
        ConcolicExplorer facade=new ConcolicExplorer(ExplorationAlgorithms.defaults().register("custom",custom),"custom");
        assertSameOutput(outputs,facade.explore(method,solver,7,1234,replay));
        assertSameOutput(outputs,facade.explore(method,graph,solver,7,1234,replay));
        assertSameOutput(outputs,facade.explore(method,graph,solver,7,1234,replay,bounded));assertEquals(3,calls[0]);
    }
    private static void assertSameOutput(List<Exploration> outputs,Exploration actual){assertSame(outputs.get(outputs.size()-1),actual);}
    @Test public void selectedImplementationExceptionsPropagateUnwrapped() throws Exception {
        Exception fault=new Exception("custom");
        ExplorationAlgorithm custom=(m,g,s,p,d,r,b,f)->{throw fault;};
        ConcolicExplorer facade=new ConcolicExplorer(ExplorationAlgorithms.defaults().register("custom",custom),"custom");
        try {facade.explore(null,null,null,1,0,null,null);fail();}catch(Exception actual){assertSame(fault,actual);}
    }
    @Test public void constructionBridgeKeepsOriginalVisibilityAndCopiesCollections() throws Exception {
        for(Class<?> type:List.of(TestInput.class,Exploration.class,PrefixMismatch.class))
            for(java.lang.reflect.Constructor<?> constructor:type.getDeclaredConstructors())
                assertFalse("Existing constructor widened: "+constructor,Modifier.isPublic(constructor.getModifiers())||Modifier.isProtected(constructor.getModifiers()));
        Method method=ExplorationPreservationTest.method(false);
        ExplorationAlgorithm custom=(m,g,s,p,d,r,b,f)->{
            Map<String,ModelValue> values=new HashMap<>(Map.of("x",new ModelValue(Sort.INT32,0)));
            TestInput input=f.testInput(values,PrimitiveExecution.run(m,g,values),42);values.clear();
            assertEquals(0,input.inputs.get("x").bits);assertEquals(42,input.producerQuery);
            List<TestInput> tests=new ArrayList<>(List.of(input));List<String> queries=new ArrayList<>(List.of("query"));
            Exploration output=f.exploration(tests,queries,List.of(),false);tests.clear();queries.clear();
            assertEquals(1,output.tests.size());assertEquals(List.of("query"),output.queries);
            PrefixMismatch mismatch=f.prefixMismatch(m,42,List.of("expected"),List.of("actual"),input.inputs);
            assertEquals(42,mismatch.queryId);assertEquals("SOLVER_REPLAY_PREFIX_MISMATCH",mismatch.getMessage());
            return output;
        };
        new ConcolicExplorer(ExplorationAlgorithms.defaults().register("custom",custom),"custom")
            .explore(method,null,1,Long.MAX_VALUE,input->{});
    }
    @Test public void namedDefaultMatchesNoArgumentFacadeAndRepeatedCallsHaveFreshRunState() throws Exception {
        ConcolicExplorer named=new ConcolicExplorer(ExplorationAlgorithms.defaults(),ExplorationAlgorithms.PREFIX_NEGATION);
        for(ConcolicExplorer facade:List.of(new ConcolicExplorer(),named,named)) {
            List<String> events=new ArrayList<>();Method method=ExplorationPreservationTest.method(false);
            Exploration result=facade.explore(method,new ExplorationPreservationTest.Scripted(events,Status.UNSAT),100,Long.MAX_VALUE,input->{});
            assertEquals(3,result.tests.size());assertFalse(result.partial);
            assertEquals(0,result.tests.get(0).inputs.get("x").bits);assertEquals(-1,result.tests.get(0).producerQuery);
            assertEquals(-1,result.tests.get(1).inputs.get("x").bits);assertEquals(1,result.tests.get(2).inputs.get("x").bits);
        }
    }
}
