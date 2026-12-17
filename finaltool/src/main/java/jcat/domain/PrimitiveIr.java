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
        public final JavaPrimitive storageType;
        public final JavaValueType valueType;
        public final long literal;
        public final List<Expr> args;
        public final SourceRef source;
        /** Source identities for each binary step in an extended infix chain. */
        public final List<SourceRef> operatorSources;
        public Expr(String op, Sort sort, String variable, long literal, List<Expr> args, SourceRef source) {
            this(op,sort,variable,literal,args,source,JavaValueType.carrier(sort));
        }
        public Expr(String op, Sort sort, String variable, long literal, List<Expr> args, SourceRef source,JavaPrimitive storageType) {
            this(op,sort,variable,literal,args,source,JavaValueType.of(storageType),operatorSources(source,args.size()));
        }
        public Expr(String op, Sort sort, String variable, long literal, List<Expr> args, SourceRef source,
                    JavaPrimitive storageType,List<SourceRef> operatorSources) {
            this(op,sort,variable,literal,args,source,JavaValueType.of(storageType),operatorSources);
        }
        public Expr(String op, Sort sort, String variable, long literal, List<Expr> args, SourceRef source,JavaValueType valueType) {
            this(op,sort,variable,literal,args,source,valueType,operatorSources(source,args.size()));
        }
        public Expr(String op, Sort sort, String variable, long literal, List<Expr> args, SourceRef source,
                    JavaValueType valueType,List<SourceRef> operatorSources) {
            this.op=op; this.sort=sort; this.variable=variable; this.literal=literal;
            this.args=List.copyOf(args); this.source=source;this.valueType=valueType;this.storageType=valueType.primitive;
            this.operatorSources=List.copyOf(operatorSources);
            if(this.operatorSources.size()!=Math.max(0,args.size()-1))throw new IllegalArgumentException("OPERATOR_SOURCE_ARITY");
        }
        private static List<SourceRef> operatorSources(SourceRef source,int arity) {
            List<SourceRef> refs=new ArrayList<>();
            for(int i=1;i<arity;i++)refs.add(source.derived("operator",i));
            return refs;
        }
    }
    public static final class Stmt {
        public final String op,label,targetLabel;
        public final Expr expression;
        public final List<Stmt> children;
        public final SourceRef source;
        public Stmt(String op, Expr expression, List<Stmt> children, SourceRef source) {
            this(op,expression,children,source,"","");
        }
        public Stmt(String op, Expr expression, List<Stmt> children, SourceRef source,String label) {
            this(op,expression,children,source,label,"");
        }
        public Stmt(String op, Expr expression, List<Stmt> children, SourceRef source,String label,String targetLabel) {
            this.op=op;this.label=label;this.targetLabel=targetLabel;this.expression=expression;this.children=List.copyOf(children);this.source=source;
        }
    }
    public static final class Parameter {
        public final String id, name;
        public final Sort sort;
        public final JavaPrimitive javaType;
        public final JavaValueType valueType;
        public Parameter(String id, String name, Sort sort) {this(id,name,JavaPrimitive.carrier(sort));}
        public Parameter(String id,String name,JavaPrimitive javaType) {this(id,name,JavaValueType.of(javaType));}
        public Parameter(String id,String name,JavaValueType valueType) {this.id=id;this.name=name;this.sort=valueType.sort;this.valueType=valueType;this.javaType=valueType.primitive;}
    }
    public static final class Method {
        public final String id, owner, name;
        public final ExecutionBounds bounds;
        public final String packageName;
        public final boolean isStatic, isVoid;
        public final Sort returns;
        public final JavaPrimitive returnType;
        public final JavaValueType valueType;
        public final List<Parameter> parameters;
        public final Stmt body;
        public Method(String id, String owner, String name, Sort returns, List<Parameter> parameters, Stmt body) {
            this(id,owner,name,JavaPrimitive.carrier(returns),parameters,body);
        }
        public Method(String id,String owner,String name,JavaPrimitive returnType,List<Parameter> parameters,Stmt body) {
            this(id,owner,name,"",true,false,returnType,parameters,body);
        }
        public Method(String id,String owner,String name,String packageName,boolean isStatic,boolean isVoid,
                      JavaPrimitive returnType,List<Parameter> parameters,Stmt body) {
            this(id,owner,name,packageName,isStatic,isVoid,JavaValueType.of(returnType),parameters,body);
        }
        public Method(String id,String owner,String name,String packageName,boolean isStatic,boolean isVoid,
                      JavaValueType valueType,List<Parameter> parameters,Stmt body) {
            this(id,owner,name,packageName,isStatic,isVoid,valueType,parameters,body,ExecutionBounds.DEFAULT);
        }
        public Method(String id,String owner,String name,String packageName,boolean isStatic,boolean isVoid,
                      JavaValueType valueType,List<Parameter> parameters,Stmt body,ExecutionBounds bounds) {
            this.bounds=Objects.requireNonNull(bounds);
            this.id=id;this.owner=owner;this.name=name;this.packageName=packageName;
            this.isStatic=isStatic;this.isVoid=isVoid;
            this.returns=valueType.sort;this.valueType=valueType;this.returnType=valueType.primitive;this.parameters=List.copyOf(parameters);this.body=body;
        }
    }
}
