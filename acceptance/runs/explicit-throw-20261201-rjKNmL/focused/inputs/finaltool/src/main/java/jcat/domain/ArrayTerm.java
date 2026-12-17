package jcat.domain;

import jcat.domain.SolverContract.Sort;
import jcat.domain.SolverContract.Term;

/** Immutable array content. Reference components store BV32 heap identities. */
public final class ArrayTerm {
    public final String component;
    public final Term term;

    private ArrayTerm(String component,Term term) {
        if(term.sort!=sort(component))throw new IllegalArgumentException("ARRAY_TERM_SORT");
        this.component=component;this.term=term;
    }

    public static Sort sort(String component) {
        switch(component) {
            case "boolean":return Sort.BOOL_ARRAY;
            case "long":return Sort.INT64_ARRAY;
            default:return Sort.INT32_ARRAY;
        }
    }
    public static Sort elementSort(String component) {return sort(component).arrayElementSort();}
    public static ArrayTerm zero(String component) {return of(component,Terms.op("array-zero",sort(component)));}
    public static ArrayTerm of(String component,Term term) {return new ArrayTerm(component,term);}
    public Term select(Term index) {return Terms.op("array-select",elementSort(component),term,index);}
    public ArrayTerm store(Term index,Term value) {
        if(value.sort!=elementSort(component))throw new IllegalArgumentException("ARRAY_ELEMENT_SORT");
        return of(component,Terms.op("array-store",sort(component),term,index,value));
    }
    public ArrayTerm choose(Term condition,ArrayTerm other) {
        if(!component.equals(other.component))throw new IllegalArgumentException("ARRAY_COMPONENT_MISMATCH");
        return of(component,Terms.op("array-ite",sort(component),condition,term,other.term));
    }
}
