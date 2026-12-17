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
        if(text.length()>ExecutionBounds.STRING_UTF16)throw new IllegalArgumentException("STRING_DOMAIN_BOUND");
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

    public static StringTerm unit(Term value) {
        return of(Terms.op("seq-char",Sort.STRING_SEQ,value));
    }
    public Term compare(StringTerm other) {
        Term leftLength=length(),rightLength=other.length();
        Term result=Terms.op("-",Sort.INT32,leftLength,rightLength);
        for(int i=ExecutionBounds.STRING_UTF16-1;i>=0;i--) {
            Term index=integer(i);
            Term left=charAt(index),right=other.charAt(index);
            Term common=Terms.op("&",Sort.BOOL,before(index,leftLength),before(index,rightLength));
            Term differs=Terms.op("&",Sort.BOOL,common,Terms.op("!=",Sort.BOOL,left,right));
            result=ReferenceInputs.ite(differs,Terms.op("-",Sort.INT32,left,right),result);
        }
        return result;
    }
    public Term javaHash() {
        Term result=integer(0),length=length(),factor=integer(31);
        for(int i=0;i<ExecutionBounds.STRING_UTF16;i++) {
            Term index=integer(i);
            Term next=Terms.op("+",Sort.INT32,Terms.op("*",Sort.INT32,result,factor),charAt(index));
            result=ReferenceInputs.ite(before(index,length),next,result);
        }
        return result;
    }
    public StringTerm replace(Term oldChar,Term newChar) {
        StringTerm empty=literal(""),result=empty;
        Term length=length();
        for(int i=0;i<ExecutionBounds.STRING_UTF16;i++) {
            Term index=integer(i),value=charAt(index);
            StringTerm replaced=unit(ReferenceInputs.ite(ReferenceInputs.eq(value,oldChar),newChar,value));
            result=result.concat(of(ReferenceInputs.ite(before(index,length),replaced.term,empty.term)));
        }
        return result;
    }
    /** Caller constrains count so a nonempty receiver's result fits the String bound. */
    public StringTerm repeat(Term count) {
        StringTerm empty=literal(""),result=empty,block=this;
        for(int bit=1;bit<=ExecutionBounds.STRING_UTF16;bit*=2) {
            Term masked=Terms.op("&",Sort.INT32,count,integer(bit));
            Term included=Terms.op("!=",Sort.BOOL,masked,integer(0));
            result=result.concat(of(ReferenceInputs.ite(included,block.term,empty.term)));
            if(bit<ExecutionBounds.STRING_UTF16)block=block.concat(block);
        }
        return result;
    }
    public Term lastIndexOf(StringTerm needle,Term from) {
        Term needleLength=needle.length();
        Term lastStart=Terms.op("-",Sort.INT32,length(),needleLength);
        Term result=integer(-1);
        // Include length itself so the empty needle can match at the end.
        for(int i=0;i<=ExecutionBounds.STRING_UTF16;i++) {
            Term index=integer(i);
            Term inRange=Terms.op("&",Sort.BOOL,Terms.op("<=",Sort.BOOL,index,from),
                Terms.op("<=",Sort.BOOL,index,lastStart));
            Term match=Terms.op("&",Sort.BOOL,inRange,slice(index,needleLength).equal(needle));
            result=ReferenceInputs.ite(match,index,result);
        }
        return result;
    }
    private static Term integer(int n){return Terms.literal(Sort.INT32,n);}
    private static Term before(Term index,Term length){return Terms.op("<",Sort.BOOL,index,length);}
}
