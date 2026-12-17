package jcat.driver;
import jcat.codec.ValueGraphCodec;
import jcat.domain.ValueGraph;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
public class ReplayPolicyValidationTest {
 @Test public void onlyDerivedStringOutcomeMayMaskIdentity() {
  int[] a={1};ValueGraph g=ValueGraphCodec.fromRuntime(Map.of("a","int[]","$outcome","int[]"),Map.of("a",a,"$outcome",a));
  for(Set<String> masked:List.of(Set.of("a"),Set.of("$outcome"))) {
   try {ReplayContract.expected(g,masked,"");fail("array/input alias mask accepted");}catch(IllegalArgumentException expected){assertEquals("UNSUPPORTED_ALIAS_MASK",expected.getMessage());}
  }
 }
}
