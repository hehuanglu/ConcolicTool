package jcat.cli;
import java.io.*;
import java.nio.file.*;
import jcat.domain.exploration.ExplorationAlgorithms;
import org.junit.Test;
import static org.junit.Assert.*;
public class ExplorationSelectionTest {
 @Test public void discoveryListsBuiltinsAndDefaultWithoutProjectOrNative()throws Exception {
  PrintStream original=System.out;ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try{System.setOut(new PrintStream(bytes));PrimitiveCheck.main(new String[]{"--list-exploration"});}finally{System.setOut(original);}
  String text=bytes.toString("UTF-8");assertTrue(text.contains("\"default\":\"prefix-negation\""));
  assertTrue(text.contains("legacy-coverage-directed"));assertTrue(text.contains("legacy-directed-v1"));
 }
 @Test public void goalsWitnessedDoesNotClaimAllModelAlternativesExhausted() {
  jcat.reporting.RunReport directed=new jcat.reporting.RunReport("S#f(I)I",100);
  directed.explorationAlgorithm(ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED);directed.explorationStopReason("GOALS_WITNESSED");directed.complete(false);
  assertTrue(directed.json().contains("\"exploration\":\"GOALS_WITNESSED\""));
  jcat.reporting.RunReport defaults=new jcat.reporting.RunReport("S#f(I)I",100);defaults.complete(false);
  assertTrue(defaults.json().contains("\"exploration\":\"EXHAUSTED_MODEL_ALTERNATIVES\""));
 }
 @Test public void invalidAndBlankStrategyRejectBeforeAnyOutputOrExecution()throws Exception {
  for(String id:new String[]{"unknown",""," "}) {
   Path parent=Files.createTempDirectory("selector-");Path output=parent.resolve("output");
   try {PrimitiveCheck.main(new String[]{parent.toString(),parent.toString(),"Sample#f(I)I",output.toString(),parent.toString(),"--exploration",id});fail();}
   catch(IllegalArgumentException expected){assertFalse(Files.exists(output));}
   finally{Files.delete(parent);}
  }
  try{PrimitiveCheck.main(new String[]{"--exploration"});fail();}catch(IllegalArgumentException expected){assertEquals("INVALID_EXPLORATION_OPTION",expected.getMessage());}
 }
}
