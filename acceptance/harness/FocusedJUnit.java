import org.junit.runner.JUnitCore;
import org.junit.runner.Request;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;

/** Run original test methods unchanged; retain full failure traces in command logs. */
public final class FocusedJUnit {
    public static void main(String[] args) throws Exception {
        int failures=0;
        Class<?> suite=Class.forName(args[0]);
        for(int i=1;i<args.length;i++) {
            Result result=new JUnitCore().run(Request.method(suite,args[i]));
            System.out.println(args[i]+": tests="+result.getRunCount()+", failures="+result.getFailureCount());
            for(Failure failure:result.getFailures())System.out.println(failure.getTrace());
            failures+=result.getFailureCount();
        }
        if(failures!=0)System.exit(1);
    }
}
