package jcat.domain;

import java.util.Objects;

/** Stable identity within one execution; content is stored separately in the heap. */
public final class ObjectId implements Comparable<ObjectId> {
    public enum Kind { STRING, ARRAY, LIST, BOXED }
    public final Kind kind;
    public final String key;

    public ObjectId(Kind kind, String key) {
        this.kind=Objects.requireNonNull(kind);
        if(key==null || key.isEmpty())throw new IllegalArgumentException("EMPTY_OBJECT_ID");
        this.key=key;
    }
    public static Kind kindOf(String type) {
        if(type.equals("java.lang.String") || type.equals("java.lang.CharSequence"))return Kind.STRING;
        if(type.endsWith("[]"))return Kind.ARRAY;
        if(type.equals("java.util.List<java.lang.Integer>"))return Kind.LIST;
        if(BoxedRecord.supported(type))return Kind.BOXED;
        throw new IllegalArgumentException("UNSUPPORTED_OBJECT_KIND: "+type);
    }
    @Override public boolean equals(Object other) {
        return other instanceof ObjectId && kind==((ObjectId)other).kind && key.equals(((ObjectId)other).key);
    }
    @Override public int hashCode(){return Objects.hash(kind,key);}
    @Override public int compareTo(ObjectId other) {
        int order=kind.compareTo(other.kind);return order!=0?order:key.compareTo(other.key);
    }
    @Override public String toString(){return kind+":"+key;}
}
