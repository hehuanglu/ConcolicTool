package jcat.domain;

import java.util.Objects;

/** Typed Java reference; null has no object identity. */
public final class RefValue {
    public final String declaredType;
    public final ObjectId objectId;
    private RefValue(String declaredType,ObjectId objectId) {
        if(!declaredType.equals("java.lang.Object"))ValueGraph.requireReferenceType(declaredType);
        this.declaredType=declaredType;this.objectId=objectId;
    }
    public static RefValue nil(String type){return new RefValue(type,null);}
    public static RefValue of(String type,ObjectId id) {
        Objects.requireNonNull(id);
        if(id.kind!=ObjectId.kindOf(type))throw new IllegalArgumentException("REFERENCE_KIND_MISMATCH");
        return new RefValue(type,id);
    }
    public boolean isNull(){return objectId==null;}
    public boolean sameObject(RefValue other) {
        return objectId==null?other.objectId==null:objectId.equals(other.objectId);
    }
}
