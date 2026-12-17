package jcat.codec;

import jcat.domain.JavaPrimitive;
import jcat.domain.SolverContract.ModelValue;
import java.util.regex.*;

/** Versioned primitive transport. No solver/source-text parsing or coercion. */
public final class PrimitiveCodec {
    private PrimitiveCodec() {}
    private static final Pattern JSON=Pattern.compile("\\{\"schemaVersion\":1,\"type\":\"(boolean|byte|short|char|int|long)\",\"bits\":\"(-?(?:0|[1-9][0-9]*))\"\\}");
    public static final class Value {
        public final JavaPrimitive type;
        public final ModelValue value;
        private Value(JavaPrimitive type,ModelValue value) {validate(type,value);this.type=type;this.value=value;}
    }
    private static void validate(JavaPrimitive type,ModelValue value) {
        if(type==null)throw new IllegalArgumentException("MISSING_PRIMITIVE_TYPE");
        if(value==null)throw new IllegalArgumentException("MISSING_PRIMITIVE_VALUE");
        if(!type.accepts(value))throw new IllegalArgumentException("INVALID_TYPED_PRIMITIVE_VALUE");
    }
    public static Object encodeRuntime(JavaPrimitive type,ModelValue value) {
        validate(type,value);
        switch(type) {
            case BOOLEAN:return Boolean.valueOf(value.bits==1);
            case BYTE:return Byte.valueOf((byte)value.bits);
            case SHORT:return Short.valueOf((short)value.bits);
            case CHAR:return Character.valueOf((char)value.bits);
            case INT:return Integer.valueOf((int)value.bits);
            case LONG:return Long.valueOf(value.bits);
            default:throw new IllegalArgumentException("UNSUPPORTED_PRIMITIVE_TYPE");
        }
    }
    public static ModelValue decodeRuntime(JavaPrimitive type,Object value) {
        if(type==null)throw new IllegalArgumentException("MISSING_PRIMITIVE_TYPE");
        if(value==null)throw new IllegalArgumentException("MISSING_PRIMITIVE_VALUE");
        Class<?> expected=type==JavaPrimitive.BOOLEAN?Boolean.class:type==JavaPrimitive.BYTE?Byte.class:
            type==JavaPrimitive.SHORT?Short.class:type==JavaPrimitive.CHAR?Character.class:
            type==JavaPrimitive.INT?Integer.class:Long.class;
        if(value.getClass()!=expected)throw new IllegalArgumentException("PRIMITIVE_RUNTIME_TYPE_MISMATCH");
        long bits=type==JavaPrimitive.BOOLEAN?((Boolean)value?1:0):type==JavaPrimitive.CHAR?(Character)value:((Number)value).longValue();
        return new ModelValue(type.sort,bits);
    }
    public static String javaLiteral(JavaPrimitive type,ModelValue value) {
        validate(type,value);
        if(type==JavaPrimitive.BOOLEAN)return value.bits==1?"true":"false";
        String literal=Long.toString(value.bits)+(type==JavaPrimitive.LONG?"L":"");
        return type.narrow()?"("+type.keyword+")("+literal+")":literal;
    }
    public static String encodeJson(JavaPrimitive type,ModelValue value) {
        validate(type,value);
        return "{\"schemaVersion\":1,\"type\":\""+type.keyword+"\",\"bits\":\""+value.bits+"\"}";
    }
    /** Accept the canonical transport grammar, not arbitrary JSON permutations. */
    public static Value decodeJson(String text) {
        if(text==null)throw new IllegalArgumentException("MISSING_PRIMITIVE_JSON");
        Matcher match=JSON.matcher(text);
        if(!match.matches())throw new IllegalArgumentException("INVALID_PRIMITIVE_JSON_OR_VERSION");
        JavaPrimitive type=JavaPrimitive.valueOf(match.group(1).toUpperCase(java.util.Locale.ROOT));
        try {
            long bits=Long.parseLong(match.group(2));
            if(!Long.toString(bits).equals(match.group(2)))throw new IllegalArgumentException("NONCANONICAL_PRIMITIVE_BITS");
            return new Value(type,new ModelValue(type.sort,bits));
        } catch(NumberFormatException failure) {throw new IllegalArgumentException("PRIMITIVE_BITS_OUT_OF_RANGE",failure);}
    }
}
