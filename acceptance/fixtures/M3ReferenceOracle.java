import java.util.*;
public class M3ReferenceOracle {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static void expect(Class<?> cls,Runnable r){try{r.run();throw new AssertionError("NO_EXCEPTION");}catch(RuntimeException e){check(e.getClass()==cls);}}
    public static void main(String[] args) {
        check(!M3References.basic(""));check(!M3References.basic("Bcd"));check(M3References.basic("Abc"));
        check(!M3References.substring("ab"));check(!M3References.substring("axx"));check(M3References.substring("abc"));
        check(M3References.first(Collections.emptyList())==-1);check(M3References.first(Arrays.asList(7,9))==7);
        expect(NullPointerException.class,()->M3References.first(null));expect(NullPointerException.class,()->M3References.first(Arrays.asList((Integer)null)));
        List<Integer> a=Arrays.asList(1,2),b=Arrays.asList(3);
        check(M3References.dual(a,b)==21);check(M3References.alias(a,a));check(!M3References.alias(a,b));check(M3References.localAlias(a)==2);
        check(M3References.array(new int[]{7},0)==7);expect(ArrayIndexOutOfBoundsException.class,()->M3References.array(new int[0],0));
        expect(ArrayIndexOutOfBoundsException.class,()->M3References.array(new int[]{7},-1));expect(NullPointerException.class,()->M3References.array(null,0));
        check(M3References.longArray(new long[]{Long.MIN_VALUE},0)==Long.MIN_VALUE);check(M3References.charArray(new char[]{0xffff},0)==0xffff);
        String s=new String(new char[]{0xd83d,0xde00,0xd800,'"','\\',0});
        check(s.length()==6);check(M3References.charAt(s,0)==0xd83d);check(M3References.slice(s,1,3).equals(new String(new char[]{0xde00,0xd800})));
        check(M3References.slice("abc",0,3).equals("abc"));check(M3References.slice("abc",3,3).equals(""));
        expect(StringIndexOutOfBoundsException.class,()->M3References.charAt("",0));expect(StringIndexOutOfBoundsException.class,()->M3References.slice("abc",2,1));
        check(!M3References.equalsText("",null));check(M3References.equalsText(s,new String(s.toCharArray())));
        expect(NullPointerException.class,()->M3References.charAt(null,0));
        check(M3References.order(new int[]{7},0)==8);check(M3References.nested("ab",0)=='a');check(M3References.nested("ab",1)=='b');
        expect(IndexOutOfBoundsException.class,()->M3References.get(Collections.emptyList(),0));
        System.out.println("M3_ORIGINAL_SOURCE_ORACLE_PASS");
    }
}
