package jcat.domain;
import jcat.domain.Semantics.*;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;
public class WrapperRegistryTest {
 TypedInvoke call(String owner,String receiver,String name,String desc,boolean statik){SourceRef ref=new SourceRef("s","f","n",0,1,"n","source");return new TypedInvoke(ref,new MethodRef("resolved",owner,name,desc,"",List.of(),List.of(),statik),statik?InvocationKind.STATIC:InvocationKind.VIRTUAL,statik?null:new ValueRef("r","b",receiver),List.of());}
 @Test public void exactOwnersDescriptorsKindsAndReceivers(){
  String[][] wrong={{"custom.Integer","custom.Integer","valueOf","(I)Ljava/lang/Integer;","true"},{"java.lang.Integer","java.lang.Boolean","intValue","()I","false"},{"java.lang.Integer","java.lang.Integer","valueOf","(Ljava/lang/String;)Ljava/lang/Integer;","true"},{"java.lang.Boolean","java.lang.Boolean","valueOf","(Ljava/lang/String;)Ljava/lang/Boolean;","true"},{"java.lang.Character","java.lang.Character","compare","(II)I","true"},{"java.lang.Math","","abs","(D)D","true"},{"java.lang.Math","","multiplyExact","(JI)J","true"},{"java.lang.StrictMath","","abs","(I)I","true"},{"java.lang.Integer","java.lang.Integer","compare","(II)I","false"}};
  for(String[] r:wrong)try{new LibraryRegistry().resolve(call(r[0],r[1],r[2],r[3],Boolean.parseBoolean(r[4])));fail(Arrays.toString(r));}catch(IllegalArgumentException ex){assertTrue(ex.getMessage().contains("UNSUPPORTED_LIBRARY_SIGNATURE"));}
  assertEquals(LibraryRegistry.Model.BOX_VALUE_OF,new LibraryRegistry().resolve(call("java.lang.Character","","valueOf","(C)Ljava/lang/Character;",true)));
  assertEquals(LibraryRegistry.Model.MATH_MULTIPLY_EXACT,new LibraryRegistry().resolve(call("java.lang.Math","","multiplyExact","(JJ)J",true)));
 }
}
