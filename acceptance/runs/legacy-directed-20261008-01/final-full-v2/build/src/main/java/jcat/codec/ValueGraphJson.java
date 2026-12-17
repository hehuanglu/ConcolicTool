package jcat.codec;

import jcat.domain.*;
import jcat.domain.ValueGraph.*;
import java.util.*;

/** Canonical graph transport, preserving every UTF-16 unit and 64-bit value. */
public final class ValueGraphJson {
    private ValueGraphJson() {}
    public static String encode(ValueGraph graph) {
        StringBuilder out=new StringBuilder("{\"schemaVersion\":1,\"roots\":{");boolean first=true;
        for(Map.Entry<String,Value> e:graph.roots.entrySet()) {
            if(!first)out.append(',');first=false;out.append(quote(e.getKey())).append(':').append(value(e.getValue()));
        }
        out.append("},\"nodes\":{");first=true;
        for(Map.Entry<String,Node> e:graph.nodes.entrySet()) {
            if(!first)out.append(',');first=false;Node n=e.getValue();
            out.append(quote(e.getKey())).append(":{\"type\":").append(quote(n.type));
            if(n.type.equals("java.lang.String")) {
                out.append(",\"units\":[");
                for(int i=0;i<n.text.length();i++){if(i>0)out.append(',');out.append((int)n.text.charAt(i));}
            } else {
                out.append(",\"elements\":[");
                for(int i=0;i<n.length();i++){if(i>0)out.append(',');out.append(value(n.elements.get(i)));}
            }
            out.append("]}");
        }
        return out.append("}}").toString();
    }
    private static String value(Value v) {
        String out="{\"type\":"+quote(v.type)+",\"kind\":"+quote(v.kind.name());
        if(v.kind==Kind.PRIMITIVE)out+=",\"bits\":"+quote(Long.toString(v.bits));
        if(v.kind==Kind.REFERENCE)out+=",\"id\":"+quote(v.reference);
        return out+"}";
    }
    private static String quote(String s) {
        StringBuilder out=new StringBuilder("\"");
        for(int i=0;i<s.length();i++) {
            char c=s.charAt(i);
            if(c=='"' || c=='\\')out.append('\\').append(c);
            else if(c<32 || c>=127)out.append(String.format(java.util.Locale.ROOT,"\\u%04x",(int)c));
            else out.append(c);
        }
        return out.append('"').toString();
    }
    public static ValueGraph decode(String json) {
        return decode(json,ValueGraph.Purpose.INPUT);
    }
    public static ValueGraph decode(String json,ValueGraph.Purpose purpose) {
        if(json==null)throw new IllegalArgumentException("MISSING_VALUE_GRAPH_JSON");
        Cursor c=new Cursor(json);Map<String,Value> roots=new TreeMap<>();Map<String,Node> nodes=new TreeMap<>();
        c.take("{\"schemaVersion\":1,\"roots\":{");
        if(!c.at("}"))do {
            String name=c.string();c.take(":");Value v=c.value();
            if(roots.put(name,v)!=null)throw c.error("DUPLICATE_ROOT");
        } while(c.comma());
        c.take("},\"nodes\":{");
        if(!c.at("}"))do {
            String id=c.string();c.take(":{\"type\":");String type=c.string();Node node;
            if(type.equals("java.lang.String")) {
                c.take(",\"units\":[");StringBuilder text=new StringBuilder();
                if(!c.at("]"))do {
                    int start=c.pos;while(c.pos<c.s.length() && Character.isDigit(c.s.charAt(c.pos)))c.pos++;
                    String unit=c.s.substring(start,c.pos);
                    try {
                        int n=Integer.parseInt(unit);
                        if(n<0 || n>65535 || !Integer.toString(n).equals(unit))throw c.error("INVALID_UTF16_UNIT");
                        text.append((char)n);
                    } catch(NumberFormatException ex){throw c.error("INVALID_UTF16_UNIT");}
                } while(c.comma());
                node=Node.string(text.toString());
            } else {
                c.take(",\"elements\":[");List<Value> elements=new ArrayList<>();
                if(!c.at("]"))do {elements.add(c.value());} while(c.comma());
                if(type.equals("java.util.List<java.lang.Integer>"))node=Node.integers(elements);
                else if(BoxedRecord.supported(type)) {
                    if(elements.size()!=1 || elements.get(0).kind!=Kind.PRIMITIVE || !elements.get(0).type.equals(BoxedRecord.primitive(type).keyword))throw c.error("BOXED_GRAPH_PAYLOAD_TYPE");
                    node=Node.boxed(type,elements.get(0).bits);
                }
                else if(type.endsWith("[]"))node=purpose==ValueGraph.Purpose.INPUT?Node.array(ValueGraph.primitive(type.substring(0,type.length()-2)),elements):Node.heapArray(ValueGraph.primitive(type.substring(0,type.length()-2)),elements);
                else throw c.error("UNSUPPORTED_NODE_TYPE");
            }
            c.take("]}");if(nodes.put(id,node)!=null)throw c.error("DUPLICATE_NODE");
        } while(c.comma());
        c.take("}}");if(c.pos!=json.length())throw c.error("TRAILING_JSON");
        ValueGraph graph=new ValueGraph(roots,nodes,purpose);
        if(!encode(graph).equals(json))throw c.error("NONCANONICAL_GRAPH_JSON");
        return graph;
    }
    private static final class Cursor {
        final String s;int pos;
        Cursor(String s){this.s=s;}
        IllegalArgumentException error(String code){return new IllegalArgumentException(code+" @ "+pos);}
        boolean at(String token){return s.startsWith(token,pos);}
        void take(String token){if(!at(token))throw error("INVALID_GRAPH_JSON_OR_VERSION");pos+=token.length();}
        boolean comma(){if(!at(","))return false;pos++;return true;}
        String string() {
            take("\"");StringBuilder out=new StringBuilder();
            while(pos<s.length()) {
                char ch=s.charAt(pos++);
                if(ch=='"')return out.toString();
                if(ch<32)throw error("INVALID_JSON_STRING");
                if(ch!='\\'){out.append(ch);continue;}
                if(pos>=s.length())throw error("INVALID_JSON_ESCAPE");
                char next=s.charAt(pos++);
                if(next=='"' || next=='\\')out.append(next);
                else if(next=='u' && pos+4<=s.length()) {
                    try {out.append((char)Integer.parseInt(s.substring(pos,pos+4),16));}
                    catch(NumberFormatException ex){throw error("INVALID_JSON_ESCAPE");}
                    pos+=4;
                } else throw error("INVALID_JSON_ESCAPE");
            }
            throw error("UNTERMINATED_JSON_STRING");
        }
        Value value() {
            take("{\"type\":");String type=string();take(",\"kind\":");String kind=string();Value v;
            if(kind.equals("NULL"))v=Value.nil(type);
            else if(kind.equals("REFERENCE")){take(",\"id\":");v=Value.ref(type,string());}
            else if(kind.equals("PRIMITIVE")) {
                take(",\"bits\":");String bits=string();
                try {
                    long n=Long.parseLong(bits);if(!Long.toString(n).equals(bits))throw error("NONCANONICAL_BITS");
                    v=Value.primitive(ValueGraph.primitive(type),n);
                } catch(NumberFormatException ex){throw error("BITS_OUT_OF_RANGE");}
            } else throw error("INVALID_VALUE_KIND");
            take("}");return v;
        }
    }
}
