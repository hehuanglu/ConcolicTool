package jcat.domain;

import jcat.domain.Semantics.*;
import java.util.*;

/** Resolved declaration plus receiver profile, never name-only dispatch. */
public final class LibraryRegistry {
    public enum Model {
        STRING_LENGTH, STRING_IS_EMPTY, STRING_CHAR_AT, STRING_SUBSTRING, STRING_SUBSTRING_FROM, STRING_EQUALS,
        STRING_CONTAINS, STRING_STARTS_WITH, STRING_STARTS_WITH_OFFSET, STRING_ENDS_WITH,
        STRING_INDEX_OF, STRING_INDEX_OF_FROM,
        STRING_CONCAT, STRING_SUB_SEQUENCE, STRING_COMPARE_TO, STRING_HASH_CODE, STRING_REPLACE_CHAR,
        STRING_REPEAT, STRING_TO_STRING, STRING_LAST_INDEX, STRING_LAST_INDEX_FROM,
        LIST_SIZE, LIST_GET, BOX_VALUE_OF, BOX_VALUE, BOX_EQUALS, BOX_COMPARE,
        MATH_ABS, MATH_MIN, MATH_MAX, MATH_ADD_EXACT, MATH_SUBTRACT_EXACT, MATH_MULTIPLY_EXACT
    }
    public Model resolve(TypedInvoke invocation) {
        MethodRef m=invocation.method;
        if(m.bindingId.isEmpty())throw unsupported(m);
        String signature=m.name+m.descriptor;
        if(m.isStatic && invocation.kind==InvocationKind.STATIC && invocation.receiver==null) {
            if(BoxedRecord.supported(m.owner)) {
                String code=m.owner.equals("java.lang.Integer")?"I":m.owner.equals("java.lang.Boolean")?"Z":"C";
                if(signature.equals("valueOf("+code+")L"+m.owner.replace('.','/')+";"))return Model.BOX_VALUE_OF;
                if(signature.equals("compare("+code+code+")I"))return Model.BOX_COMPARE;
            }
            if(m.owner.equals("java.lang.Math")) {
                boolean unary=m.name.equals("abs");
                if(m.descriptor.equals(unary?"(I)I":"(II)I") || m.descriptor.equals(unary?"(J)J":"(JJ)J")) {
                    switch(m.name) {
                        case "abs":return Model.MATH_ABS;case "min":return Model.MATH_MIN;case "max":return Model.MATH_MAX;
                        case "addExact":return Model.MATH_ADD_EXACT;case "subtractExact":return Model.MATH_SUBTRACT_EXACT;
                        case "multiplyExact":return Model.MATH_MULTIPLY_EXACT;default:break;
                    }
                }
            }
            throw unsupported(m);
        }
        if(m.isStatic || invocation.kind==InvocationKind.STATIC || invocation.receiver==null)
            throw unsupported(m);
        if(m.owner.equals("java.lang.String") && invocation.receiver.type.equals("java.lang.String")) {
            if(signature.equals("length()I"))return Model.STRING_LENGTH;
            if(signature.equals("isEmpty()Z") && invocation.kind==InvocationKind.VIRTUAL)return Model.STRING_IS_EMPTY;
            if(signature.equals("charAt(I)C"))return Model.STRING_CHAR_AT;
            if(signature.equals("substring(II)Ljava/lang/String;"))return Model.STRING_SUBSTRING;
            if(signature.equals("substring(I)Ljava/lang/String;") && invocation.kind==InvocationKind.VIRTUAL)return Model.STRING_SUBSTRING_FROM;
            if(signature.equals("equals(Ljava/lang/Object;)Z"))return Model.STRING_EQUALS;
            if(invocation.kind==InvocationKind.VIRTUAL) {
                switch(signature) {
                    case "contains(Ljava/lang/CharSequence;)Z": return Model.STRING_CONTAINS;
                    case "startsWith(Ljava/lang/String;)Z": return Model.STRING_STARTS_WITH;
                    case "startsWith(Ljava/lang/String;I)Z": return Model.STRING_STARTS_WITH_OFFSET;
                    case "endsWith(Ljava/lang/String;)Z": return Model.STRING_ENDS_WITH;
                    case "indexOf(Ljava/lang/String;)I": return Model.STRING_INDEX_OF;
                    case "indexOf(Ljava/lang/String;I)I": return Model.STRING_INDEX_OF_FROM;
                    case "concat(Ljava/lang/String;)Ljava/lang/String;": return Model.STRING_CONCAT;
                    case "subSequence(II)Ljava/lang/CharSequence;": return Model.STRING_SUB_SEQUENCE;
                    case "compareTo(Ljava/lang/String;)I": return Model.STRING_COMPARE_TO;
                    case "hashCode()I": return Model.STRING_HASH_CODE;
                    case "replace(CC)Ljava/lang/String;": return Model.STRING_REPLACE_CHAR;
                    case "repeat(I)Ljava/lang/String;": return Model.STRING_REPEAT;
                    case "toString()Ljava/lang/String;": return Model.STRING_TO_STRING;
                    case "lastIndexOf(Ljava/lang/String;)I": return Model.STRING_LAST_INDEX;
                    case "lastIndexOf(Ljava/lang/String;I)I": return Model.STRING_LAST_INDEX_FROM;
                    default: break;
                }
            }
        }
        if(BoxedRecord.supported(m.owner) && invocation.kind==InvocationKind.VIRTUAL && invocation.receiver.type.equals(m.owner)) {
            if(signature.equals("equals(Ljava/lang/Object;)Z"))return Model.BOX_EQUALS;
            if(m.owner.equals("java.lang.Integer") && Set.of("intValue()I","byteValue()B","shortValue()S","longValue()J").contains(signature) ||
               m.owner.equals("java.lang.Boolean") && signature.equals("booleanValue()Z") ||
               m.owner.equals("java.lang.Character") && signature.equals("charValue()C"))return Model.BOX_VALUE;
        }
        // A declaration in java.util.List is the modeled contract. An arbitrary
        // override in a subtype can change behavior and is not automatically modeled.
        if(m.owner.equals("java.util.List") && invocation.kind==InvocationKind.INTERFACE &&
                invocation.receiver.type.equals("java.util.List<java.lang.Integer>")) {
            if(m.name.equals("size") && m.descriptor.equals("()I"))return Model.LIST_SIZE;
            if(m.name.equals("get") && m.descriptor.equals("(I)Ljava/lang/Object;"))return Model.LIST_GET;
        }
        throw unsupported(m);
    }
    private IllegalArgumentException unsupported(MethodRef m) {
        return new IllegalArgumentException("UNSUPPORTED_LIBRARY_SIGNATURE: "+m.signature());
    }
}
