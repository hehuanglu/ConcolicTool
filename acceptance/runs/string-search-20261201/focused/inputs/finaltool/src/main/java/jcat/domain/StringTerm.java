package jcat.domain;

import java.util.Objects;
import jcat.domain.SolverContract.Sort;
import jcat.domain.SolverContract.Term;

/** Solver-neutral UTF-16 sequence content, independent of reference identity. */
public final class StringTerm {
    public final Term term;
    private StringTerm(Term term) {
        if(term.sort!=Sort.STRING_SEQ)throw new IllegalArgumentException("STRING_TERM_SORT");
        this.term=term;
    }
    public static StringTerm input(String id){return new StringTerm(Terms.variable(Sort.STRING_SEQ,id));}
    public static StringTerm of(Term term){return new StringTerm(term);}
    public static StringTerm literal(String text) {
        Objects.requireNonNull(text);
        if(text.length()>16)throw new IllegalArgumentException("STRING_DOMAIN_BOUND");
        // Hex digits encode UTF-16 units without depending on Java/SMT escaping.
        StringBuilder units=new StringBuilder();
        for(int i=0;i<text.length();i++)units.append(String.format(java.util.Locale.ROOT,"%04x",(int)text.charAt(i)));
        return new StringTerm(new Term("seq-literal:"+units,Sort.STRING_SEQ,java.util.List.of()));
    }
    public Term length(){return Terms.op("seq-length",Sort.INT32,term);}
    public Term withinBound(){return Terms.op("seq-bound16",Sort.BOOL,term);}
    public Term charAt(Term index){return Terms.op("seq-nth",Sort.INT32,term,index);}
    public StringTerm slice(Term begin,Term count){return new StringTerm(Terms.op("seq-extract",Sort.STRING_SEQ,term,begin,count));}
    public StringTerm concat(StringTerm other){return new StringTerm(Terms.op("seq-concat",Sort.STRING_SEQ,term,other.term));}
    public Term equal(StringTerm other){return Terms.op("==",Sort.BOOL,term,other.term);}
    public Term contains(StringTerm needle){return Terms.op("seq-contains",Sort.BOOL,term,needle.term);}
    public Term startsWith(StringTerm prefix){return Terms.op("seq-prefix",Sort.BOOL,term,prefix.term);}
    public Term endsWith(StringTerm suffix){return Terms.op("seq-suffix",Sort.BOOL,term,suffix.term);}
    public Term indexOf(StringTerm needle,Term from){return Terms.op("seq-index",Sort.INT32,term,needle.term,from);}
}
