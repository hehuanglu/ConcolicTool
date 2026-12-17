package jcat.domain;

import jcat.domain.Semantics.*;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class LibraryRegistryTest {
    private TypedInvoke invocation(String owner,String receiver,String name,String descriptor,boolean statik) {
        SourceRef source=new SourceRef("snapshot","file","call",0,1,"call","source");
        MethodRef method=new MethodRef("binding",owner,name,descriptor,"",List.of(),List.of("java.util.List"),statik);
        InvocationKind kind=statik?InvocationKind.STATIC:owner.equals("java.util.List")?InvocationKind.INTERFACE:InvocationKind.VIRTUAL;
        return new TypedInvoke(source,method,kind,statik?null:new ValueRef("recv","binding-recv",receiver),List.of());
    }
    @Test public void exactScopedContractsResolve() {
        LibraryRegistry r=new LibraryRegistry();
        assertEquals(LibraryRegistry.Model.STRING_LENGTH,r.resolve(invocation("java.lang.String","java.lang.String","length","()I",false)));
        assertEquals(LibraryRegistry.Model.STRING_CHAR_AT,r.resolve(invocation("java.lang.String","java.lang.String","charAt","(I)C",false)));
        assertEquals(LibraryRegistry.Model.STRING_SUBSTRING,r.resolve(invocation("java.lang.String","java.lang.String","substring","(II)Ljava/lang/String;",false)));
        assertEquals(LibraryRegistry.Model.STRING_IS_EMPTY,r.resolve(invocation("java.lang.String","java.lang.String","isEmpty","()Z",false)));
        assertEquals(LibraryRegistry.Model.STRING_SUBSTRING_FROM,r.resolve(invocation("java.lang.String","java.lang.String","substring","(I)Ljava/lang/String;",false)));
        assertEquals(LibraryRegistry.Model.STRING_EQUALS,r.resolve(invocation("java.lang.String","java.lang.String","equals","(Ljava/lang/Object;)Z",false)));
        assertEquals(LibraryRegistry.Model.LIST_SIZE,r.resolve(invocation("java.util.List","java.util.List<java.lang.Integer>","size","()I",false)));
        assertEquals(LibraryRegistry.Model.LIST_GET,r.resolve(invocation("java.util.List","java.util.List<java.lang.Integer>","get","(I)Ljava/lang/Object;",false)));
    }
    @Test public void sameNamedCustomOverridesWrongGenericOverloadsAndStaticCallsAreRejected() {
        List<TypedInvoke> wrong=List.of(
            invocation("sample.Custom","sample.Custom","size","()I",false),
            invocation("sample.CustomList","java.util.List<java.lang.Integer>","get","(I)Ljava/lang/Object;",false),
            invocation("java.util.List","java.util.List<java.lang.Long>","get","(I)Ljava/lang/Object;",false),
            invocation("java.lang.String","java.lang.String","substring","(J)Ljava/lang/String;",false),
            invocation("java.util.List","java.util.List<java.lang.Integer>","size","()I",true));
        for(TypedInvoke call:wrong)try {new LibraryRegistry().resolve(call);fail(call.method.signature());}
        catch(IllegalArgumentException expected){assertTrue(expected.getMessage().startsWith("UNSUPPORTED_LIBRARY_SIGNATURE"));}
    }
}
