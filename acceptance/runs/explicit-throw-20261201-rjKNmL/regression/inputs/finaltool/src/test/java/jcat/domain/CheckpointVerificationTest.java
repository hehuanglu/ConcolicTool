package jcat.domain;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.PrimitiveExecution.*;
import jcat.domain.SolverContract.*;
import jcat.codec.*;
import jcat.driver.*;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** Reviewed supplemental Java 11 matrix, with raw replays outside temporary dirs. */
public class CheckpointVerificationTest {
    private Path project,source,evidence;private JdtFrontend.Result frontend;private int ordinal;
    @Before public void prepare() throws Exception {
        evidence=Paths.get(System.getProperty("jcat.checkpoint.evidence",System.getProperty("java.io.tmpdir"))).resolve("checkpoint-"+UUID.randomUUID());Files.createDirectory(evidence);
        project=evidence.resolve("project");source=project.resolve("src/main/java");Files.createDirectories(source);
        Path root=Paths.get(System.getProperty("jcat.corpus")).toAbsolutePath().getParent();
        for(String file:List.of("M3Checkpoint","M3CheckpointUnsupported","M3References"))Files.copy(root.resolve("acceptance/fixtures/"+file+".java"),source.resolve(file+".java"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));assertTrue(frontend.index.usable());
    }
    private Method method(String name) {String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));}
    private Map<String,ModelValue> inputs(Method m,Object... args) {Map<String,String> types=new TreeMap<>();Map<String,Object> values=new TreeMap<>();for(int i=0;i<args.length;i++){Parameter p=m.parameters.get(i);types.put(p.id,p.valueType.keyword);values.put(p.id,args[i]);}return new ReferenceInputs(m).encode(ValueGraphCodec.fromRuntime(types,values));}
    private Outcome check(String name,String exception,Object expected,Object... args) throws Exception {
        Method m=method(name);Map<String,ModelValue> in=inputs(m,args);Outcome o=PrimitiveExecution.run(m,in);assertFalse(name,o.partial);assertEquals(name,exception,o.exception);
        if(exception.isEmpty()) {
            if(o.value.sort==Sort.REFERENCE) {
                Object actual=ValueGraphCodec.runtime(new ReferenceInputs(m).postGraph(in,o)).get("$outcome");
                if(expected==null)assertNull(actual);else if(expected instanceof String)assertEquals(expected,actual);
            } else assertEquals(name,expected instanceof Boolean?((Boolean)expected?1:0):expected instanceof Character?(Character)expected:((Number)expected).longValue(),o.value.bits);
        }
        Path out=evidence.resolve(name+"-"+ordinal++);new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,out);
        return o;
    }
    @Test public void utf16AndSignedIndexBoundaryMatrix() throws Exception {
        for(String text:List.of("","a",new String(new char[]{0,'"','\\',0xc190,0xd800,0xd83d,0xde00}),"abcdefghijklmnop")) {
            check("stringLength","",text.length(),text);
            for(int i:new int[]{Integer.MIN_VALUE,-1,0,text.length()-1,text.length(),Integer.MAX_VALUE})
                check("charAt",i<0||i>=text.length()?"java.lang.StringIndexOutOfBoundsException":"",i<0||i>=text.length()?0:text.charAt(i),text,i);
            for(int[] pair:List.of(new int[]{0,0},new int[]{0,text.length()},new int[]{text.length(),text.length()},new int[]{-1,0},new int[]{0,text.length()+1},new int[]{1,0},new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE})) {
                int b=pair[0],e=pair[1];boolean valid=b>=0 && b<=e && e<=text.length();
                check("slice",valid?"":"java.lang.StringIndexOutOfBoundsException",valid?text.substring(b,e):null,text,b,e);
            }
            check("equalsText","",true,text,new String(text.toCharArray()));check("equalsText","",false,text,null);
        }
        check("stringLength","java.lang.NullPointerException",null,(Object)null);
        check("nestedSlice","",'b',"abc",0,2,1);check("nestedSlice","java.lang.StringIndexOutOfBoundsException",null,"abc",0,2,2);
        check("substringOrder","","bc","abc",1,1);
    }
    @Test public void referenceAliasDistinctNullAndRebinding() throws Exception {
        String a=new String("x"),b=new String("x");check("stringIdentity","",true,a,a);check("stringIdentity","",false,a,b);
        check("stringIdentity","",true,null,null);check("stringIdentity","",false,a,null);
        check("stringRebind","","x",a,b);check("stringRebind","",null,a,null);
    }
    @Test public void fiveTypesMultipleWritesOverflowAndAlias() throws Exception {
        Object[][] cases={{"byte",new byte[]{127,0},(byte)1},{"short",new short[]{32767,0},(short)1},{"char",new char[]{65535,0},(char)1},{"int",new int[]{Integer.MAX_VALUE,0},1},{"long",new long[]{Long.MAX_VALUE,0},1L}};
        for(Object[] c:cases) {
            String name=(String)c[0];Object a=c[1];
            check(name+"Multiple","",a,a,a,0,0,c[2]);
            Object distinct=java.lang.reflect.Array.newInstance(a.getClass().getComponentType(),2);java.lang.reflect.Array.set(distinct,0,java.lang.reflect.Array.get(a,0));
            check(name+"Multiple","",a,a,distinct,0,1,c[2]);
            check(name+"Multiple","java.lang.ArrayIndexOutOfBoundsException",null,a,a,0,-1,c[2]);
            check(name+"Multiple","java.lang.NullPointerException",null,a,null,0,0,c[2]);
            check(name+"Guard","",false,null,0);check(name+"Guard","",false,a,-1);check(name+"Guard","",false,a,Integer.MAX_VALUE);
            Object empty=java.lang.reflect.Array.newInstance(a.getClass().getComponentType(),0);check(name+"Guard","",false,empty,0);
            Object eight=java.lang.reflect.Array.newInstance(a.getClass().getComponentType(),8);check(name+"Guard","",false,eight,7);
            check(name+"Guard","",true,a,0);
        }
    }
    @Test public void repeatedAllocationAndLoopBoundDisposition() throws Exception {
        for(int n:new int[]{0,1,3}) {check("repeated","",new int[]{Math.max(0,n-1)},n);check("repeatedDistinct","",n==0,n);}
        for(String name:List.of("repeated","repeatedDistinct")){Method m=method(name);Outcome o=PrimitiveExecution.run(m,inputs(m,4));assertTrue(o.partial);assertEquals("LOOP_BOUND",o.boundReason);}
    }
    @Test public void explicitUnsupportedOperationDispositions() throws Exception {
        // The experience-data scope explicitly opens these exact signatures;
        // retain their Java assertions rather than treating them as exclusions.
        check("isEmpty","",true,"");check("isEmpty","",false,new String(new char[]{0,0xd800}));
        check("isEmpty","java.lang.NullPointerException",null,(Object)null);
        check("overload","","bc","abc",1);check("overload","","","abc",3);
        check("overload","java.lang.StringIndexOutOfBoundsException",null,"abc",-1);
        check("overload","java.lang.NullPointerException",null,null,0);
        // M3-NL reviewed these three integral lvalue contexts IN_SCOPE. The
        // unchanged Java fixture is now an oracle, rather than an exclusion.
        for(String name:List.of("compound","prefix","postfix")) {
            check(name,"",name.equals("postfix")?5:6,new int[]{5},0);
            check(name,"",name.equals("postfix")?Integer.MAX_VALUE:Integer.MIN_VALUE,new int[]{Integer.MAX_VALUE},0);
            check(name,"java.lang.NullPointerException",null,null,0);
            check(name,"java.lang.ArrayIndexOutOfBoundsException",null,new int[0],0);
        }
        // The array extensions now include these unchanged Java fixtures.
        check("multidimensional","",7,(Object)new int[][]{{7},{9}});
        check("multidimensional","java.lang.NullPointerException",null,(Object)new int[][]{null});
        check("booleans","",true,new boolean[]{true,false});
        check("booleans","java.lang.ArrayIndexOutOfBoundsException",null,new boolean[0]);
        check("enhanced","",6,new int[]{1,2,3});
        check("enhanced","",0,new int[0]);
        check("enhanced","java.lang.NullPointerException",null,(Object)null);
        try {method("objects");fail("objects accepted");}
        catch(IllegalArgumentException expected){assertFalse(expected.getMessage().isEmpty());}
        for(String name:List.of("derivedIdentity","literalIdentity")) {
            Method m=method(name);try {PrimitiveExecution.run(m,inputs(m,"x"));fail(name+" accepted");}catch(IllegalArgumentException expected){assertTrue(expected.getMessage(),expected.getMessage().contains("IDENTITY"));}
        }
    }
    @Test public void palindromeFirstMismatchHasRealUtf16Witness() throws Exception {
        Method m=method("palindrome");ReferenceInputs pool=new ReferenceInputs(m);Parameter s=m.parameters.get(0);
        Map<String,ModelValue> seed=inputs(m,"ab");SymbolicReference r=pool.reference(s,seed);Term length=r.stringContent.length();
        List<Term> constraints=new ArrayList<>(pool.constraints());
        constraints.add(Terms.op("!=",Sort.BOOL,Terms.variable(Sort.INT32,s.id),Terms.literal(Sort.INT32,0)));
        constraints.add(Terms.op(">",Sort.BOOL,length,Terms.literal(Sort.INT32,1)));
        constraints.add(Terms.op("!=",Sort.BOOL,r.stringContent.charAt(Terms.literal(Sort.INT32,0)),r.stringContent.charAt(Terms.op("-",Sort.INT32,length,Terms.literal(Sort.INT32,1)))));
        try(Z3Solver solver=new Z3Solver(Paths.get(System.getProperty("jcat.native")))) {
            SolverContract.Result model=solver.solve(constraints,5000);assertEquals(SolverContract.Status.SAT,model.status);
            Files.writeString(evidence.resolve("palindrome-query.smt2"),solver.constraintsEvidence());Files.writeString(evidence.resolve("palindrome-model.txt"),solver.modelEvidence());
            Map<String,ModelValue> in=pool.decode(model.values);String text=pool.reference(s,in).node.text;
            assertTrue(text.length()>1);assertNotEquals(text.charAt(0),text.charAt(text.length()-1));Outcome o=PrimitiveExecution.run(m,in);assertEquals(0,o.value.bits);
            new JavaReplay().verify(m,new ConcolicExplorer.TestInput(in,o),source,evidence.resolve("palindrome-witness"));
            Files.writeString(evidence.resolve("palindrome-witness-graph.json"),ValueGraphJson.encode(pool.preGraph(in)));
        }
        check("palindrome","",true,"손");check("palindrome","",true,"");check("palindrome","",false,"ab");
        Outcome bounded=PrimitiveExecution.run(m,inputs(m,"abcdefghijklmnop"));assertFalse(bounded.partial);
        bounded=PrimitiveExecution.run(m,inputs(m,"aaaaaaaaaaaaaaaa"));assertTrue(bounded.partial);assertEquals("LOOP_BOUND",bounded.boundReason);
    }
}
