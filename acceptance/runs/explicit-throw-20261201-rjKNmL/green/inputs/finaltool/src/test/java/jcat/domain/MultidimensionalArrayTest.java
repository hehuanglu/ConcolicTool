package jcat.domain;

import jcat.codec.*;
import jcat.domain.PrimitiveExecution.Outcome;
import jcat.domain.PrimitiveIr.Method;
import jcat.domain.PrimitiveIr.Parameter;
import jcat.domain.SolverContract.*;
import jcat.driver.JavaReplay;
import jcat.frontend.*;
import jcat.solver.Z3Solver;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class MultidimensionalArrayTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path source;
    private JdtFrontend.Result frontend;

    @Before public void prepare() throws Exception {
        Path project=temp.newFolder().toPath();
        source=Files.createDirectories(project.resolve("src/main/java"));
        Files.writeString(source.resolve("Matrix.java"),String.join("\n",
            "public class Matrix {",
            "  public static int update(int[][] a, int[] row, int i) {",
            "    a[i][0] += 3; return a[i] == row ? row[0] : -1;",
            "  }",
            "  public static int[][] replace(int[][] a, int[] row) { a[1] = row; return a; }",
            "  public static int[][][] create(int n, int m) { return new int[n][m][]; }",
            "  public static int tooManyArrays() { return new int[8][8][8][1].length; }",
            "  public static int rectangle(int n) {",
            "    int[][] a = new int[n][2]; a[0][1] = 13; return a[1].length + a[1][1];",
            "  }",
            "  public static int[][] build(int k) {",
            "    int[] row = {k}; int[][] a = {row, null, {k + 1, 0}, row};",
            "    a[3][0]++; return a;",
            "  }",
            "  public static int dimensionOrder(int n) { int[][] a = new int[-1][1/n]; return a.length; }",
            "  public static boolean branch(int[][] a, int i) { return a[i][0] == 37; }",
            "  public static boolean wide(long[][] a, int i) {",
            "    a[i][0]++; return a[i][0] == Long.MIN_VALUE;",
            "  }",
            "  public static boolean[][] flags(boolean[][] a, boolean[] row, boolean flip) {",
            "    a[0] = row; a[0][0] ^= flip; return a;",
            "  }",
            "  public static boolean flagBranch(boolean[][] a, int i) {",
            "    a[i][0] ^= true; return a[i][0];",
            "  }",
            "  public static boolean[][][] flagDefaults(boolean initial) {",
            "    boolean[][][] a = new boolean[1][2][2]; a[0][0][1] = initial;",
            "    return a;",
            "  }",
            "}"));
        frontend=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),project.resolve("snapshot"));
        assertTrue(frontend.index.usable());
    }

    private Method method(String name) {
        String id=frontend.index.methods.values().stream().filter(m->m.name.equals(name)).findFirst().get().bindingId;
        return new PrimitiveLowerer(frontend.registry).lower(frontend.index.methodSources.get(id));
    }

    private Map<String,ModelValue> input(Method method,Object... args) {
        Map<String,String> types=new TreeMap<>();
        Map<String,Object> values=new TreeMap<>();
        for(int i=0;i<args.length;i++) {
            Parameter parameter=method.parameters.get(i);
            types.put(parameter.id,parameter.valueType.keyword);
            values.put(parameter.id,args[i]);
        }
        return new ReferenceInputs(method).encode(ValueGraphCodec.fromRuntime(types,values));
    }

    private Outcome replay(Method method,Map<String,ModelValue> input) throws Exception {
        Outcome outcome=PrimitiveExecution.run(method,input);
        assertFalse(outcome.partial);
        verify(method,input,outcome);
        return outcome;
    }

    private void verify(Method method,Map<String,ModelValue> input,Outcome outcome) throws Exception {
        new JavaReplay().verify(method,new ConcolicExplorer.TestInput(input,outcome),source,temp.newFolder().toPath().resolve("replay"));
    }

    @Test public void raggedRowsAliasesAndExceptions() throws Exception {
        Method update=method("update");
        int[] row={4};
        int[][] matrix={row,null,{1,2}};
        assertEquals(7,replay(update,input(update,matrix,row,0)).value.bits);
        assertEquals(-1,replay(update,input(update,matrix,new int[]{4},0)).value.bits);
        assertEquals("java.lang.NullPointerException",replay(update,input(update,matrix,row,1)).exception);
        assertEquals("java.lang.ArrayIndexOutOfBoundsException",replay(update,input(update,matrix,row,3)).exception);
        assertEquals("java.lang.ArrayIndexOutOfBoundsException",replay(update,input(update,new int[][]{new int[0]},row,0)).exception);
        Method replace=method("replace");
        Map<String,ModelValue> in=input(replace,matrix,row);
        Outcome outcome=replay(replace,in);
        int[][] result=(int[][])ValueGraphCodec.runtime(new ReferenceInputs(replace).postGraph(in,outcome)).get("$outcome");
        assertSame(result[0],result[1]);
        assertArrayEquals(new int[]{1,2},result[2]);
    }

    @Test public void partialDimensionsInitializersAndCodec() throws Exception {
        Method create=method("create");
        Map<String,ModelValue> in=input(create,2,3);
        ValueGraph graph=new ReferenceInputs(create).postGraph(in,replay(create,in));
        int[][][] cube=(int[][][])ValueGraphCodec.runtime(graph).get("$outcome");
        assertEquals(2,cube.length);
        assertEquals(3,cube[0].length);
        assertNotSame(cube[0],cube[1]);
        assertNull(cube[0][0]);
        assertEquals("java.lang.NegativeArraySizeException",replay(create,input(create,0,-1)).exception);
        Method rectangle=method("rectangle");
        assertEquals(2,replay(rectangle,input(rectangle,2)).value.bits);
        Method tooMany=method("tooManyArrays");
        Outcome bounded=PrimitiveExecution.run(tooMany,input(tooMany));
        assertTrue(bounded.partial);
        assertEquals(Long.valueOf(256),bounded.boundDetails.get("rectangularObjectLimit"));
        Method order=method("dimensionOrder");
        assertEquals("java.lang.ArithmeticException",replay(order,input(order,0)).exception);

        Method build=method("build");
        in=input(build,6);
        Outcome built=replay(build,in);
        graph=new ReferenceInputs(build).postGraph(in,built);
        String json=ValueGraphJson.encode(graph);
        int[][] matrix=(int[][])ValueGraphCodec.runtime(ValueGraphJson.decode(json,ValueGraph.Purpose.POST_STATE)).get("$outcome");
        assertSame(matrix[0],matrix[3]);
        assertNull(matrix[1]);
        assertArrayEquals(new int[]{7},matrix[0]);
        assertArrayEquals(new int[]{7,0},matrix[2]);
        // Equal contents with distinct identity must still fail the independent replay check.
        String id=graph.roots.get("$outcome").reference;
        matrix[3]=matrix[0].clone();
        ValueGraph distinct=ValueGraphCodec.fromRuntime(Map.of("matrix","int[][]"),Map.of("matrix",matrix));
        Map<String,ValueGraph.Node> wrongHeap=new HashMap<>(distinct.nodes);
        wrongHeap.remove(distinct.roots.get("matrix").reference);
        wrongHeap.put(id,distinct.node(distinct.roots.get("matrix")));
        Outcome wrong=new Outcome(built.value,"",built.decisions,built.visited,built.cfgEdges,false,"",wrongHeap);
        try {verify(build,in,wrong);fail("Replay accepted a broken row alias");}
        catch(java.io.IOException expected){assertTrue(expected.getMessage(),expected.getMessage().contains("JAVA_REPLAY_FAILED"));}
    }

    @Test public void solverCanChangeTheSelectedRowAndItsContents() throws Exception {
        Method method=method("branch");
        Map<String,ModelValue> in=input(method,new int[][]{{0},null},0);
        assertEquals(1,solveBranchWithIndex(method,in).value.bits);
    }

    @Test public void longRowsPreserve64BitOverflowInReplayAndSolver() throws Exception {
        Method method=method("wide");
        assertEquals(1,replay(method,input(method,new long[][]{{Long.MAX_VALUE}},0)).value.bits);
        assertEquals(1,solveBranchWithIndex(method,input(method,new long[][]{{0},null},0)).value.bits);
    }

    @Test public void booleanRowsPreserveDefaultsAliasesAndTypedWrites() throws Exception {
        Method flags=method("flags");
        boolean[] row={false};
        Map<String,ModelValue> in=input(flags,new boolean[][]{null,row},row,true);
        ValueGraph graph=new ReferenceInputs(flags).postGraph(in,replay(flags,in));
        boolean[][] matrix=(boolean[][])ValueGraphCodec.runtime(ValueGraphJson.decode(ValueGraphJson.encode(graph),
            ValueGraph.Purpose.POST_STATE)).get("$outcome");
        assertSame(matrix[0],matrix[1]);
        assertArrayEquals(new boolean[]{true},matrix[0]);

        Method defaults=method("flagDefaults");
        in=input(defaults,true);
        graph=new ReferenceInputs(defaults).postGraph(in,replay(defaults,in));
        boolean[][][] cube=(boolean[][][])ValueGraphCodec.runtime(graph).get("$outcome");
        assertArrayEquals(new boolean[]{false,true},cube[0][0]);
        assertArrayEquals(new boolean[]{false,false},cube[0][1]);

        Method branch=method("flagBranch");
        assertEquals(1,solveBranchWithIndex(branch,input(branch,new boolean[][]{{true},null},0)).value.bits);
    }

    private Outcome solveBranchWithIndex(Method method,Map<String,ModelValue> in) throws Exception {
        ReferenceInputs references=new ReferenceInputs(method);
        Outcome initial=PrimitiveExecution.run(method,in);
        List<Term> constraints=new ArrayList<>(references.constraints());
        for(PrimitiveExecution.Decision decision:initial.decisions)
            if(decision.nodeId.contains("nonnull") || decision.nodeId.contains("in-bounds"))constraints.add(decision.constraint());
        constraints.add(initial.value.term);
        constraints.add(ReferenceInputs.eq(Terms.variable(Sort.INT32,method.parameters.get(1).id),Terms.literal(Sort.INT32,1)));
        String nativePath=System.getProperty("jcat.native");
        Assume.assumeNotNull(nativePath);
        try(Z3Solver solver=new Z3Solver(Paths.get(nativePath))) {
            SolverContract.Result result=solver.solve(constraints,5000);
            assertEquals(Status.SAT,result.status);
            return replay(method,references.decode(result.values));
        }
    }
}
