package jcat.domain;

import java.util.*;
import jcat.domain.Semantics.SourceRef;
import jcat.domain.SolverContract.Sort;

/** Structured control-flow IR. No compiler objects or source-text evaluation. */
public final class PrimitiveIr {
    private PrimitiveIr() {}
    public static final class Expr {
        public final String op, variable;
        public final Sort sort;
        public final int literal;
        public final List<Expr> args;
        public final SourceRef source;
        public Expr(String op, Sort sort, String variable, int literal, List<Expr> args, SourceRef source) {
            this.op=op; this.sort=sort; this.variable=variable; this.literal=literal;
            this.args=List.copyOf(args); this.source=source;
        }
    }
    public static final class Stmt {
        public final String op;
        public final Expr expression;
        public final List<Stmt> children;
        public final SourceRef source;
        public Stmt(String op, Expr expression, List<Stmt> children, SourceRef source) {
            this.op=op; this.expression=expression; this.children=List.copyOf(children); this.source=source;
        }
    }
    public static final class Parameter {
        public final String id, name;
        public final Sort sort;
        public Parameter(String id, String name, Sort sort) {this.id=id;this.name=name;this.sort=sort;}
    }
    public static final class Method {
        public final String id, owner, name;
        public final Sort returns;
        public final List<Parameter> parameters;
        public final Stmt body;
        public Method(String id, String owner, String name, Sort returns, List<Parameter> parameters, Stmt body) {
            this.id=id;this.owner=owner;this.name=name;this.returns=returns;this.parameters=List.copyOf(parameters);this.body=body;
        }
    }
}
