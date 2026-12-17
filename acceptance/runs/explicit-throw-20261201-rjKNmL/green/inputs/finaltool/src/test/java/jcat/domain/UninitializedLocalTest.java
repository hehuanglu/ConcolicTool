package jcat.domain;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;
import jcat.frontend.*;
import jcat.driver.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class UninitializedLocalTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path root,source;
    private JdtFrontend.Result parsed;
    private String id;
    private Method lower(String body) throws Exception {
        root=temp.newFolder().toPath();source=root.resolve("src");Files.createDirectory(source);
        Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
        parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(source),List.of()),root.resolve("snapshot"));
        assertTrue(parsed.index.usable());
        id=parsed.index.methods.values().stream().filter(m->m.name.equals("f")).findFirst().get().bindingId;
        return new PrimitiveLowerer(parsed.registry).lower(parsed.index.methodSources.get(id));
    }
    private void replay(Method method,int x,int expected) throws Exception {
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            Map<String,ModelValue> inputs=Map.of(method.parameters.get(0).id,new ModelValue(Sort.INT32,x));
            ControlFlowGraph graph=ControlFlowGraph.build(method,mode);
            PrimitiveExecution.Outcome outcome=PrimitiveExecution.run(method,graph,inputs);
            assertFalse(outcome.partial);assertEquals("",outcome.exception);assertEquals(expected,outcome.value.bits);
            ConcolicExplorer.TestInput input=new ConcolicExplorer.TestInput(inputs,outcome);
            Path run=temp.newFolder().toPath();
            new JavaReplay().verify(method,input,root.resolve("snapshot/src"),run.resolve("original"));
            BranchInstrumentation.Plan plan=new BranchInstrumentation().prepare(parsed.registry,parsed.index.methodSources.get(id),
                root.resolve("snapshot"),root.resolve("snapshot/src"),run.resolve("instrumented"),mode);
            new JavaBranchReplay().verify(method,input,plan,run.resolve("trace"),System.nanoTime()+30_000_000_000L);
        }
    }
    @Test public void branchAndBlankFinalAssignmentAreNotDefaultInitialized() throws Exception {
        Method m=lower("int y;if(x>0)y=7;else y=9;return y;");replay(m,1,7);replay(m,0,9);
        m=lower("final int y;if(x>0)y=7;else y=9;return y;");replay(m,1,7);replay(m,0,9);
    }
    @Test public void fragmentsAndForDeclarationsPreserveOrder() throws Exception {
        Method m=lower("int a,b=x+1,c;a=b+2;c=a+b;return c;");replay(m,0,4);
        m=lower("int r=0;for(int i,j=0;(i=j)<2;j++){r+=i;}return r+x;");replay(m,0,1);
    }
    @Test public void narrowTypesAndBindingScopesRemainDistinct() throws Exception {
        Method m=lower("byte b;short s;char c;boolean flag;b=(byte)x;s=(short)x;c=(char)x;flag=x>0;return b+s+c+(flag?1:0);");
        replay(m,-1,65533);replay(m,128,129);
        m=lower("int r=0;{int y;y=1;r+=y;}{int y;y=2;r+=y;}return r+x;");replay(m,0,3);
    }
    @Test public void loopDeclarationHasARealSourceNodeAndNoAssignment() throws Exception {
        Method m=lower("int r=0;for(int i=0;i<2;i++){int y;y=x+i;r+=y;}return r;");
        replay(m,2,5);
        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
            ControlFlowGraph graph=ControlFlowGraph.build(m,mode);
            ControlFlowGraph.Node declaration=graph.nodes.values().stream().filter(n->n.kind.name().equals("DECLARE")).findFirst().get();
            assertEquals("source",declaration.source.role);
            assertEquals("y",Files.readString(source.resolve("Sample.java")).substring(declaration.source.start,declaration.source.start+declaration.source.length));
            assertEquals("declare",declaration.expression.op);assertTrue(declaration.expression.args.isEmpty());
            assertEquals(JavaPrimitive.INT,declaration.expression.storageType);
        }
    }
    @Test public void invalidJavaReadIsRejectedBeforeLowering() throws Exception {
        for(String body:List.of("int y;return y;","int y;if(x>0)y=1;return y;")) {
            root=temp.newFolder().toPath();source=root.resolve("src");Files.createDirectory(source);
            Files.writeString(source.resolve("Sample.java"),"public class Sample {public static int f(int x){"+body+"}}");
            parsed=new JdtFrontend().parse(new ProjectEnvironment(root,List.of(source),List.of()),root.resolve("snapshot"));
            assertFalse(parsed.index.usable());
        }
    }
    @Test public void malformedIrCannotReadZeroOrPreviousDeclarationValue() {
        Semantics.SourceRef s=new Semantics.SourceRef("snapshot","Sample.java","method",0,10,"method","source");
        Expr declaration=new Expr("declare",Sort.INT32,"y",0,List.of(),s.derived("declare",0));
        Expr one=new Expr("literal",Sort.INT32,"",1,List.of(),s.derived("one",0));
        Expr assignment=new Expr("assign",Sort.INT32,"y",0,List.of(one),s.derived("assign",0));
        Expr read=new Expr("variable",Sort.INT32,"y",0,List.of(),s.derived("read",0));
        for(List<Stmt> prefix:List.of(List.<Stmt>of(),List.of(new Stmt("eval",assignment,List.of(),assignment.source)))) {
            List<Stmt> statements=new ArrayList<>(prefix);
            statements.add(new Stmt("declare",declaration,List.of(),declaration.source));
            statements.add(new Stmt("return",read,List.of(),read.source));
            Method m=new Method("m","Sample","f",Sort.INT32,List.of(),new Stmt("block",null,statements,s));
            try {PrimitiveExecution.run(m,Map.of());fail("No zero or stale value may be read");}
            catch(IllegalStateException expected) {assertTrue(expected.getMessage().startsWith("UNINITIALIZED_LOCAL:"));}
        }
    }
}
