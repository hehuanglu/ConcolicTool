package jcat.domain;
import java.util.*;

/** Operational limits are separate from Java outcomes and generated input domains. */
public final class ExecutionBounds {
 public static final int INPUT_CONTAINER=8, STRING_UTF16=16, POST_ARRAY=128;
 public static final ExecutionBounds DEFAULT=new ExecutionBounds("D08_D15_V1",8,Long.MAX_VALUE,Integer.MAX_VALUE,Map.of());
 public final String revision;public final int arrayLength, allocations;public final long allocatedCells;
 public final SortedMap<Integer,Integer> loopLimits;
 public ExecutionBounds(String revision,int arrayLength,long allocatedCells,int allocations,Map<Integer,Integer> loops) {
  if(arrayLength<0||arrayLength>POST_ARRAY||allocatedCells<0||allocations<0||loops.values().stream().anyMatch(n->n<1||n>26))throw new IllegalArgumentException("INVALID_EXECUTION_BOUNDS");
  this.revision=Objects.requireNonNull(revision);this.arrayLength=arrayLength;this.allocatedCells=allocatedCells;this.allocations=allocations;
  loopLimits=Collections.unmodifiableSortedMap(new TreeMap<>(loops));
 }
 public int loopLimit(int originalSourceStart){return loopLimits.getOrDefault(originalSourceStart,3);}
 public boolean scoped(){return !revision.equals(DEFAULT.revision);}
 /** Exact binding AND unchanged full source bytes; no name/type heuristic. */
 public static ExecutionBounds reviewed(String binding,String sourceSha256) {
  String key=binding+"@"+sourceSha256;
  switch(key) {
   case "Lprob_0003;.lengthOfLongestSubstring(Ljava/lang/String;)I@7e7c7043eb96191900074120cc61f428be1f78d938063a9545d7e15bdc084e78":return six(128,Map.of(149,16,254,16));
   case "Lprob_0242;.isAnagram(Ljava/lang/String;Ljava/lang/String;)Z@23e965e08f1669416fb464e59541ecafeae5a7e256208e0c6b98c53f6a6e23ca":return six(26,Map.of(186,16,319,26));
   case "Lprob_0383;.canConstruct(Ljava/lang/String;Ljava/lang/String;)Z@07f5ee5d4cf8d9f0fc6269243ff9c7143e0ec1cef0be6a9619c1b347304cb936":return six(26,Map.of(129,16,238,16));
   case "Lprob_0387;.firstUniqChar(Ljava/lang/String;)I@a39847dc5a23b69a4c3e9f88636df304048e27fccdce474486dc8e67776b0f8b":return six(26,Map.of(128,16,214,16));
   case "Lprob_0389;.findTheDifference(Ljava/lang/String;Ljava/lang/String;)C@ca74e4a74c00e6fa7ecb5533bb159829da4e772f4aff9a04958f6e3d3e457c6a":return six(26,Map.of(115,16,210,17));
   case "Lprob_0424;.characterReplacement(Ljava/lang/String;I)I@7f3a884ce6dedd4e81dbb11ad0b021b1a389a1470cad51ecb972b4a6bfe5b5e9":return six(26,Map.of(169,16));
   default:return DEFAULT;
  }
 }
 private static ExecutionBounds six(int cells,Map<Integer,Integer> loops){return new ExecutionBounds("M3_NL_SIX_HEAP_LOOP_V1",cells,cells,1,loops);}
}
