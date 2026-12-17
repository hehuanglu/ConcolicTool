package jcat.solver;
import java.nio.file.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
import jcat.domain.*;
import jcat.domain.SolverContract.*;
public class EncodingDagTest {
 private Z3Solver solver()throws Exception{return new Z3Solver(Paths.get(System.getProperty("jcat.native")));}
 private Term eq(Term t,Sort s,long n){return Terms.op("==",Sort.BOOL,t,Terms.literal(s,n));}
 @Test public void sharedDagMatchesIndependentJava11Overflow()throws Exception {
  assertTrue(System.getProperty("java.version").startsWith("11."));
  Term input=Terms.variable(Sort.INT32,"dag/input"),expression=input;
  int expected=-4097;for(int i=0;i<26;i++){expected+=expected;expression=Terms.op("+",Sort.INT32,expression,expression);}
  System.out.println("INDEPENDENT_JAVA11_OVERFLOW="+expected);
  try(Z3Solver s=solver()){
   assertEquals(Status.SAT,s.solve(List.of(eq(input,Sort.INT32,-4097),eq(expression,Sort.INT32,expected)),5000).status);
   assertEquals(Status.UNSAT,s.solve(List.of(eq(input,Sort.INT32,-4097),Terms.not(eq(expression,Sort.INT32,expected))),5000).status);
  }
 }
 @Test public void everySolveRegistersSharedVariableAndNewAssignment()throws Exception {
  Term input=Terms.variable(Sort.INT32,"shared/input");
  try(Z3Solver s=solver()){for(int n:new int[]{7,8,-1}){Result r=s.solve(List.of(eq(input,Sort.INT32,n)),5000);assertEquals(Status.SAT,r.status);assertEquals(n,r.values.get("shared/input").bits);assertEquals(Sort.INT32,r.values.get("shared/input").sort);}}
 }
 @Test public void typeRegistryResetsBetweenQueriesAndRejectsWithinQueryConflict()throws Exception {
  Term intValue=Terms.variable(Sort.INT32,"typed/input"),charValue=Terms.variable(Sort.CHAR16,"typed/input");
  try(Z3Solver s=solver()){
   Result i=s.solve(List.of(eq(intValue,Sort.INT32,-1)),5000);assertEquals(Status.SAT,i.status);assertEquals(-1,i.values.get("typed/input").bits);
   Result c=s.solve(List.of(eq(charValue,Sort.CHAR16,65535)),5000);assertEquals(Status.SAT,c.status);assertEquals(65535,c.values.get("typed/input").bits);assertEquals(Sort.CHAR16,c.values.get("typed/input").sort);
   assertEquals(Status.ERROR,s.solve(List.of(eq(intValue,Sort.INT32,-1),eq(charValue,Sort.CHAR16,65535)),5000).status);
   Result again=s.solve(List.of(eq(intValue,Sort.INT32,8)),5000);assertEquals(Status.SAT,again.status);assertEquals(8,again.values.get("typed/input").bits);
  }
 }
}
