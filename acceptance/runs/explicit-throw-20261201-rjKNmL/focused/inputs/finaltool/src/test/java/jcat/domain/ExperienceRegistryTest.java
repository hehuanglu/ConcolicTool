package jcat.domain;
import jcat.domain.Semantics.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class ExperienceRegistryTest {
    private TypedInvoke call(String owner,String name,String descriptor,InvocationKind kind,String receiver) {
        SourceRef s=new SourceRef("synthetic","fixture","node",0,1,"node","source");
        MethodRef m=new MethodRef("resolved-synthetic-binding",owner,name,descriptor,"java.lang.String",List.of(),List.of(owner),false);
        return new TypedInvoke(s,m,kind,new ValueRef("receiver","binding",receiver),List.of());
    }
    @Test public void exactNewStringSignaturesAndNegativeOwnerReceiverOverloadKind() {
        LibraryRegistry registry=new LibraryRegistry();
        assertEquals(LibraryRegistry.Model.STRING_IS_EMPTY,registry.resolve(call("java.lang.String","isEmpty","()Z",InvocationKind.VIRTUAL,"java.lang.String")));
        assertEquals(LibraryRegistry.Model.STRING_SUBSTRING_FROM,registry.resolve(call("java.lang.String","substring","(I)Ljava/lang/String;",InvocationKind.VIRTUAL,"java.lang.String")));
        for(TypedInvoke invalid:List.of(call("Fake","isEmpty","()Z",InvocationKind.VIRTUAL,"Fake"),
                call("java.lang.String","isEmpty","()Z",InvocationKind.VIRTUAL,"java.lang.CharSequence"),
                call("java.lang.String","substring","(J)Ljava/lang/String;",InvocationKind.VIRTUAL,"java.lang.String"),
                call("java.lang.String","isEmpty","()Z",InvocationKind.INTERFACE,"java.lang.String"),
                call("java.lang.String","substring","(I)Ljava/lang/String;",InvocationKind.INTERFACE,"java.lang.String"))) {
            try {registry.resolve(invalid);fail("invalid dispatch accepted: "+invalid.method.signature()+" "+invalid.kind);}
            catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("UNSUPPORTED_LIBRARY_SIGNATURE"));}
        }
    }
}
