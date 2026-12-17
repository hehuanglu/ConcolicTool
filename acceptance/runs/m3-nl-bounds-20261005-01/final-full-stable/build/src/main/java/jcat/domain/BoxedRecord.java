package jcat.domain;

import jcat.domain.SolverContract.*;
import java.util.*;

/** Immutable typed payload. ObjectId/null belong to the enclosing reference. */
public final class BoxedRecord {
    public final String type;
    public final JavaPrimitive primitive;
    public final long bits;
    public final Term payload;
    public BoxedRecord(String type,long bits,Term payload) {
        this.type=type;this.primitive=primitive(type);
        if(bits<primitive.min || bits>primitive.max || payload.sort!=payloadSort(type))
            throw new IllegalArgumentException("BOXED_PAYLOAD_TYPE_OR_RANGE");
        this.bits=bits;this.payload=Objects.requireNonNull(payload);
    }
    public static boolean supported(String type) {
        return Set.of("java.lang.Integer","java.lang.Boolean","java.lang.Character").contains(type);
    }
    public static JavaPrimitive primitive(String type) {
        switch(type) {
            case "java.lang.Integer":return JavaPrimitive.INT;
            case "java.lang.Boolean":return JavaPrimitive.BOOLEAN;
            case "java.lang.Character":return JavaPrimitive.CHAR;
            default:throw new IllegalArgumentException("UNSUPPORTED_BOX_TYPE: "+type);
        }
    }
    public static Sort payloadSort(String type) {return type.equals("java.lang.Character")?Sort.CHAR16:primitive(type).sort;}
    public static String wrapper(JavaPrimitive type) {
        switch(type) {
            case INT:return "java.lang.Integer";case BOOLEAN:return "java.lang.Boolean";case CHAR:return "java.lang.Character";
            default:throw new IllegalArgumentException("UNSUPPORTED_BOXING_PRIMITIVE: "+type);
        }
    }
    public static Term pack(String type,Term term) {
        return type.equals("java.lang.Character")?Terms.op("box-char16",Sort.CHAR16,term):term;
    }
    public Term promoted() {return primitive==JavaPrimitive.CHAR?Terms.op("unbox-char16",Sort.INT32,payload):payload;}
}
