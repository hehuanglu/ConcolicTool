package jcat.domain;

import java.util.List;
import jcat.domain.SolverContract.*;

public final class Terms {
    private Terms() {}
    public static Term literal(Sort sort, long value) {return new Term("const:"+value,sort,List.of());}
    public static Term variable(Sort sort, String id) {return new Term("var:"+id,sort,List.of());}
    public static Term op(String operator, Sort sort, Term... args) {return new Term(operator,sort,List.of(args));}
    public static Term not(Term value) {return op("!",Sort.BOOL,value);}
}
