public class Oracle {
 static int count;static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError();count++;}
 public static void main(String[] args){
  for(int x:new int[]{Integer.MIN_VALUE,-1,0,1,Integer.MAX_VALUE}){
   eq(x<0?-1:x==0?0:1,BoundedQueue.value(x));
   if(x<=0)eq(x<0?-1:10,BoundedQueue.exception(x));
   else {try{BoundedQueue.exception(x);throw new AssertionError("missing target exception");}
    catch(ArithmeticException target){count++;}}
  }System.out.println("ORIGINAL_JAVA_BOUNDED_SOURCE_ASSERTIONS="+count);
 }}