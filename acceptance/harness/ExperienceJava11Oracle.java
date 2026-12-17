/** Independent original-Java assertions, no JCAT implementation imports. */
public class ExperienceJava11Oracle {
    static void eq(Object actual,Object expected){if(!java.util.Objects.equals(actual,expected))throw new AssertionError("expected="+expected+", actual="+actual);}
    interface Action {void run();}
    static void exception(Class<?> type,Action action){try{action.run();}catch(Throwable actual){if(actual.getClass()==type)return;throw new AssertionError("wrong exception",actual);}throw new AssertionError("missing exception");}
    public static void main(String[] args) {
        eq(ExperienceSmall.constantInt(0),2147483647);eq(ExperienceSmall.constantInt(Integer.MAX_VALUE),Integer.MIN_VALUE);
        eq(ExperienceSmall.constantKinds(),Long.MIN_VALUE+32639L);eq(ExperienceSmall.shadow(1),Integer.MIN_VALUE);
        eq(ExperienceSmall.empty(""),true);eq(ExperienceSmall.empty(new String(new char[]{0,0xd800})),false);
        exception(NullPointerException.class,()->ExperienceSmall.empty(null));
        String text=new String(new char[]{0,'"','\\',0xd800,0xd83d,0xde00});
        eq(ExperienceSmall.tail(text,0),text);eq(ExperienceSmall.tail(text,3),new String(new char[]{0xd800,0xd83d,0xde00}));
        eq(ExperienceSmall.tail(text,6),"");
        for(int begin:new int[]{-1,7,Integer.MIN_VALUE,Integer.MAX_VALUE})exception(StringIndexOutOfBoundsException.class,()->ExperienceSmall.tail(text,begin));
        exception(NullPointerException.class,()->ExperienceSmall.tail(null,0));
        int[] state={0};exception(NullPointerException.class,()->ExperienceSmall.tailOrder(null,state));eq(state[0],1);
        int[] normal={0};eq(ExperienceSmall.tailOrder("abc",normal),2);eq(normal[0],1);
        eq(ExperienceSmall.tailIdentity(text,0),true);
        // Plausible wrong predicates/outcomes are rejected independently.
        if(ExperienceSmall.empty(new String(new char[]{0})))throw new AssertionError("NUL is not empty");
        if(ExperienceSmall.tail(text,3).length()!=3)throw new AssertionError("UTF16 slice");
        System.out.println("INDEPENDENT_JAVA11_CONSTANT_EMPTY_SUBSTRING_ORDER_IDENTITY_ORACLE_PASS");
    }
}
