package jcat.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** M1 API only. Implementations and Java bit-vector rules belong to M2. */
public interface SolverContract extends AutoCloseable {
    enum Status { SAT, UNSAT, UNKNOWN, ERROR }
    enum Sort {
        BOOL, INT32, INT64, CHAR16, REFERENCE, INT32_ARRAY, INT64_ARRAY, STRING_SEQ, BOOL_ARRAY;

        public Sort arrayElementSort() {
            switch(this) {
                case BOOL_ARRAY:return BOOL;
                case INT32_ARRAY:return INT32;
                case INT64_ARRAY:return INT64;
                default:return null;
            }
        }
    }
    final class Term {
        public final String operator;
        public final Sort sort;
        public final List<Term> operands;
        public Term(String operator, Sort sort, List<Term> operands) {
            this.operator = Objects.requireNonNull(operator); this.sort = Objects.requireNonNull(sort);
            this.operands = List.copyOf(operands);
        }
        @Override public String toString() {
            return "(" + sort + " " + operator + (operands.isEmpty()?"":" " + operands) + ")";
        }
    }
    final class ModelValue {
        public final Sort sort;
        public final long bits;
        public final String text;
        public ModelValue(Sort sort, long bits) {
            this.sort = Objects.requireNonNull(sort); this.bits = bits;this.text=null;
            if(sort==Sort.STRING_SEQ)throw new IllegalArgumentException("STRING_MODEL_REQUIRES_UTF16");
        }
        public ModelValue(String text) {
            this.sort=Sort.STRING_SEQ;this.text=Objects.requireNonNull(text);this.bits=0;
            if(text.length()>16)throw new IllegalArgumentException("STRING_DOMAIN_BOUND");
        }
    }
    final class Result {
        public final Status status;
        public final Map<String, ModelValue> values;
        public final String diagnostic;
        public Result(Status status, Map<String, ModelValue> values, String diagnostic) {
            this.status = Objects.requireNonNull(status); this.values = Map.copyOf(values);
            this.diagnostic = Objects.requireNonNull(diagnostic);
            if (status != Status.SAT && !values.isEmpty()) throw new IllegalArgumentException("Model on non-SAT result");
        }
    }
    Result solve(List<Term> constraints, long timeoutMillis);
    @Override void close();
}
