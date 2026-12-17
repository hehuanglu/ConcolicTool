package jcat.domain;

import jcat.domain.SolverContract.*;
import java.util.*;

/** Declared Java type, separate from the solver's promoted int32/int64 carrier. */
public enum JavaPrimitive {
    BOOLEAN("boolean",Sort.BOOL,0,1), INT("int",Sort.INT32,Integer.MIN_VALUE,Integer.MAX_VALUE), LONG("long",Sort.INT64,Long.MIN_VALUE,Long.MAX_VALUE),
    BYTE("byte",Sort.INT32,-128,127), SHORT("short",Sort.INT32,-32768,32767), CHAR("char",Sort.INT32,0,65535);
    public final String keyword;
    public final Sort sort;
    public final long min,max;
    JavaPrimitive(String keyword,Sort sort,long min,long max) {this.keyword=keyword;this.sort=sort;this.min=min;this.max=max;}
    public boolean narrow() {return this==BYTE || this==SHORT || this==CHAR;}
    public boolean accepts(ModelValue value) {return value!=null && value.sort==sort && value.bits>=min && value.bits<=max;}
    public long convert(long bits) {
        if(this==BOOLEAN && bits!=0 && bits!=1) throw new IllegalArgumentException("INVALID_BOOLEAN");
        return this==BYTE?(byte)bits:this==SHORT?(short)bits:this==CHAR?(char)bits:this==INT?(int)bits:bits;
    }
    public Term convert(Term term) {
        if((term.sort==Sort.BOOL)!=(sort==Sort.BOOL))throw new IllegalArgumentException("CONVERSION_SORT_MISMATCH");
        if(term.sort!=Sort.BOOL && term.sort!=Sort.INT32 && term.sort!=Sort.INT64)throw new IllegalArgumentException("CONVERSION_SORT_MISMATCH");
        return narrow() || term.sort!=sort?Terms.op("cast:"+keyword,sort,term):term;
    }
    public List<Term> inputConstraints(String id) {
        if(!narrow())return List.of();
        Term variable=Terms.variable(sort,id);
        return List.of(Terms.op(">=",Sort.BOOL,variable,Terms.literal(sort,min)),
                Terms.op("<=",Sort.BOOL,variable,Terms.literal(sort,max)));
    }
    public static JavaPrimitive carrier(Sort sort) {
        if(sort==Sort.BOOL)return BOOLEAN;
        if(sort==Sort.INT32)return INT;
        if(sort==Sort.INT64)return LONG;
        throw new IllegalArgumentException("UNSUPPORTED_JAVA_CARRIER: "+sort);
    }
}
