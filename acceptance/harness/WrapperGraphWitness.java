import jcat.domain.*;
import jcat.codec.*;
import jcat.driver.*;
import java.nio.file.*;
import java.util.*;

/** Saved three-codec witness, with original runtime objects as the independent input. */
public class WrapperGraphWitness {
 public static void main(String[] args) throws Exception {
  Path out=Paths.get(args[0]);Files.createDirectory(out);
  Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();
  Object[][] specimens={{"Integer",new Integer(Integer.MIN_VALUE),new Integer(0),new Integer(Integer.MAX_VALUE)},
   {"Boolean",new Boolean(false),new Boolean(true)},
   {"Character",new Character((char)0),new Character((char)0xc190),new Character((char)0xd800),new Character((char)0xd83d),new Character((char)0xde00),new Character((char)0xffff)}};
  for(Object[] row:specimens) {
   String type="java.lang."+row[0];
   for(int i=1;i<row.length;i++) {
    Object value=row[i];String name=row[0]+Integer.toString(i);
    types.put(name,type);roots.put(name,value);types.put(name+"Alias",type);roots.put(name+"Alias",value);
    Object distinct=type.equals("java.lang.Integer")?new Integer((Integer)value):type.equals("java.lang.Boolean")?new Boolean((Boolean)value):new Character((Character)value);
    types.put(name+"Distinct",type);roots.put(name+"Distinct",distinct);
   }
   types.put(row[0]+"Null",type);roots.put(row[0]+"Null",null);
  }
  ValueGraph g=ValueGraphCodec.fromRuntime(types,roots);String json=ValueGraphJson.encode(g);
  Files.writeString(out.resolve("runtime-input-graph.json"),json+"\n");
  String expected=ReplayObservation.observe(types,roots,Set.of(),"");Files.writeString(out.resolve("runtime-observation.json"),expected+"\n");
  Map<String,Object> decoded=ValueGraphCodec.runtime(ValueGraphJson.decode(json));
  String observed=ReplayObservation.observe(types,decoded,Set.of(),"");Files.writeString(out.resolve("json-runtime-observation.json"),observed+"\n");
  if(!expected.equals(observed))throw new AssertionError("JSON_RUNTIME_CONTENT_TYPE_NULL_ALIAS");
  ValueGraphCodec.Source source=ValueGraphCodec.source(g);StringBuilder body=new StringBuilder("import java.util.*;import java.nio.file.*;import jcat.driver.*;public class WrapperGraphSourceWitness{public static void main(String[]args)throws Exception{");
  body.append(source.declarations).append("Map<String,String> types=new TreeMap<>();Map<String,Object> roots=new TreeMap<>();");
  g.roots.forEach((name,v)->body.append("types.put(").append(ReplayObservation.quote(name)).append(',').append(ReplayObservation.quote(v.type)).append(");roots.put(").append(ReplayObservation.quote(name)).append(',').append(source.roots.get(name)).append(");"));
  body.append("Files.writeString(Paths.get(args[0]),ReplayObservation.observe(types,roots,Set.of(),\"\")+\"\\n\");}}");
  Files.writeString(out.resolve("WrapperGraphSourceWitness.java"),body);
  Map<String,String> malformed=new LinkedHashMap<>();
  malformed.put("schema",json.replace("\"schemaVersion\":1","\"schemaVersion\":2"));
  malformed.put("duplicate-key",json.replace("\"schemaVersion\":1","\"schemaVersion\":1,\"schemaVersion\":1"));
  malformed.put("unknown-kind",json.replace("\"kind\":\"NULL\"","\"kind\":\"UNRESOLVED\""));
  malformed.put("integer-overflow",json.replace("-2147483648","-2147483649"));
  malformed.put("char-overflow",json.replace("65535","65536"));
  malformed.put("wrong-payload-type",json.replace("\"type\":\"char\"","\"type\":\"int\""));
  malformed.put("trailing-content",json+"x");
  for(Map.Entry<String,String> e:malformed.entrySet()) {
   Files.writeString(out.resolve("invalid-"+e.getKey()+".json"),e.getValue());
   try{ValueGraphJson.decode(e.getValue());throw new AssertionError("MALFORMED_ACCEPTED:"+e.getKey());}
   catch(IllegalArgumentException rejected){Files.writeString(out.resolve("invalid-"+e.getKey()+"-verdict.txt"),rejected.toString()+"\n");}
  }
  System.out.println("RUNTIME_JSON_CODEC_ROOTS="+roots.size()+";MALFORMED_CONTROLS="+malformed.size());
 }
}
