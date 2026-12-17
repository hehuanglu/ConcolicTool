package jcat.domain;

import jcat.domain.SolverContract.Sort;
import jcat.domain.SolverContract.Term;

/** Immutable one-dimensional integral array content. */
public final class ArrayTerm {
    public final JavaPrimitive component;
    public final Term term;
    private ArrayTerm(JavaPrimitive component,Term term) {
        if(component==JavaPrimitive.BOOLEAN || term.sort!=sort(component))throw new IllegalArgumentException("ARRAY_TERM_SORT");
        this.component=component;this.term=term;
    }
    public static Sort sort(JavaPrimitive component){return component==JavaPrimitive.LONG?Sort.INT64_ARRAY:Sort.INT32_ARRAY;}
    public static ArrayTerm zero(JavaPrimitive component){return new ArrayTerm(component,Terms.op("array-zero",sort(component)));}
    public static ArrayTerm of(JavaPrimitive component,Term term){return new ArrayTerm(component,term);}
    public Term select(Term index){return Terms.op("array-select",component.sort,term,index);}
    public ArrayTerm store(Term index,Term value) {
        if(value.sort!=component.sort)throw new IllegalArgumentException("ARRAY_ELEMENT_SORT");
        return new ArrayTerm(component,Terms.op("array-store",sort(component),term,index,value));
    }
    public ArrayTerm choose(Term condition,ArrayTerm other) {
        if(component!=other.component)throw new IllegalArgumentException("ARRAY_COMPONENT_MISMATCH");
        return new ArrayTerm(component,Terms.op("array-ite",sort(component),condition,term,other.term));
    }
}
