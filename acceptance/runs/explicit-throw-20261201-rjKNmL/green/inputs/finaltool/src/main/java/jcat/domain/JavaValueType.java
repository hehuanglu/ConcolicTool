package jcat.domain;

import jcat.domain.SolverContract.*;
import java.util.*;

/** Declared storage type; references have their own carrier, never numeric null sentinels. */
public final class JavaValueType {
    public final JavaPrimitive primitive;
    public final Sort sort;
    public final String keyword;
    private JavaValueType(JavaPrimitive primitive,String keyword) {
        this.primitive=primitive;this.keyword=keyword;this.sort=primitive==null?Sort.REFERENCE:primitive.sort;
    }
    public static JavaValueType of(JavaPrimitive primitive){return new JavaValueType(Objects.requireNonNull(primitive),primitive.keyword);}
    public static JavaValueType reference(String type) {
        if(!type.equals("java.lang.Object"))ValueGraph.requireReferenceType(type);
        return new JavaValueType(null,type);
    }
    public static JavaValueType carrier(Sort sort) {
        return sort==Sort.REFERENCE?reference("java.lang.Object"):of(JavaPrimitive.carrier(sort));
    }
    public boolean reference(){return primitive==null;}
    public boolean accepts(ModelValue value) {
        return reference()?value!=null && value.sort==Sort.REFERENCE && value.bits>=0:primitive.accepts(value);
    }
    public List<Term> inputConstraints(String id){return reference()?List.of():primitive.inputConstraints(id);}
    public boolean narrow(){return !reference() && primitive.narrow();}
}
