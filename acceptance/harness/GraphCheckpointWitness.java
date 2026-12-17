import jcat.domain.*;
import jcat.codec.*;
import jcat.driver.*;
import java.nio.file.*;
import java.util.*;

/** Saved three-codec witness, with original runtime objects as the independent input. */
public class GraphCheckpointWitness {
 public static void main(String[] args) throws Exception {
  Path out=Paths.get(args[0]);Files.createDirectory(out);
  Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
  String units=new String(new char[]{0,'"','\\',0xc190,0xd800,0xdc00,0xd83d,0xde00});
  String[] texts={new String(new char[0]),new String(new char[]{0xc190}),new String("abcdefghijklmnop"),units};
  for(int i=0;i<texts.length;i++) {
   types.put("text"+i,"java.lang.String");roots.put("text"+i,texts[i]);
   types.put("text"+i+"Alias","java.lang.String");roots.put("text"+i+"Alias",texts[i]);
   types.put("text"+i+"Distinct","java.lang.String");roots.put("text"+i+"Distinct",new String(texts[i].toCharArray()));
  }
  types.put("textNull","java.lang.String");roots.put("textNull",null);
  Object[][] arrays={{"byte",new byte[]{-128,127}},{"short",new short[]{-32768,32767}},
   {"char",new char[]{0,0xd800,0xffff}},{"int",new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE}},
   {"long",new long[]{Long.MIN_VALUE,Long.MAX_VALUE}}};
  for(Object[] row:arrays) {
   String name=(String)row[0],type=name+"[]";Object value=row[1];
   String[] suffixes={"","Alias","Distinct","Empty","One","Eight","Null"};
   Object[] values={value,value,copy(value),java.lang.reflect.Array.newInstance(value.getClass().getComponentType(),0),
    java.lang.reflect.Array.newInstance(value.getClass().getComponentType(),1),java.lang.reflect.Array.newInstance(value.getClass().getComponentType(),8),null};
   for(int i=0;i<suffixes.length;i++){types.put(name+suffixes[i],type);roots.put(name+suffixes[i],values[i]);}
  }
  ValueGraph g=ValueGraphCodec.fromRuntime(types,roots);String json=ValueGraphJson.encode(g);
  Files.writeString(out.resolve("runtime-input-graph.json"),json+"\n");
  String expected=ReplayObservation.observe(types,roots,Set.of(),"");Files.writeString(out.resolve("runtime-observation.json"),expected+"\n");
  Map<String,Object> decoded=ValueGraphCodec.runtime(ValueGraphJson.decode(json));
  String observed=ReplayObservation.observe(types,decoded,Set.of(),"");Files.writeString(out.resolve("json-runtime-observation.json"),observed+"\n");
  if(!expected.equals(observed))throw new AssertionError("JSON_RUNTIME_CONTENT_TYPE_NULL_ALIAS");
  ValueGraphCodec.Source source=ValueGraphCodec.source(g);StringBuilder body=new StringBuilder("import java.util.*;import java.nio.file.*;import jcat.driver.*;public class GraphSourceWitness{public static void main(String[]args)throws Exception{");
  body.append(source.declarations).append("Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();");
  g.roots.forEach((name,v)->body.append("types.put(").append(ReplayObservation.quote(name)).append(',').append(ReplayObservation.quote(v.type)).append(");roots.put(").append(ReplayObservation.quote(name)).append(',').append(source.roots.get(name)).append(");"));
  body.append("Files.writeString(Paths.get(args[0]),ReplayObservation.observe(types,roots,Set.of(),\"\")+\"\\n\");}}");
  Files.writeString(out.resolve("GraphSourceWitness.java"),body);
  Map<String,String> malformed=new LinkedHashMap<>();
  malformed.put("schema",json.replace("\"schemaVersion\":1","\"schemaVersion\":2"));
  malformed.put("duplicate-key",json.replace("\"schemaVersion\":1","\"schemaVersion\":1,\"schemaVersion\":1"));
  malformed.put("unknown-kind",json.replace("\"kind\":\"NULL\"","\"kind\":\"UNRESOLVED\""));
  malformed.put("long-overflow",json.replace("-9223372036854775808","-9223372036854775809"));
  malformed.put("trailing-content",json+"x");
  for(Map.Entry<String,String> e:malformed.entrySet()) {
   Files.writeString(out.resolve("invalid-"+e.getKey()+".json"),e.getValue());
   try{ValueGraphJson.decode(e.getValue());throw new AssertionError("MALFORMED_ACCEPTED:"+e.getKey());}
   catch(IllegalArgumentException rejected){Files.writeString(out.resolve("invalid-"+e.getKey()+"-verdict.txt"),rejected.toString()+"\n");}
  }
  System.out.println("RUNTIME_JSON_CODEC_ROOTS="+roots.size()+";MALFORMED_CONTROLS="+malformed.size());
 }
 private static Object copy(Object original) {int n=java.lang.reflect.Array.getLength(original);Object copy=java.lang.reflect.Array.newInstance(original.getClass().getComponentType(),n);System.arraycopy(original,0,copy,0,n);return copy;}
}
