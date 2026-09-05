package jcat.frontend;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.JavaPrimitive;
import jcat.domain.Semantics.SourceRef;
import jcat.domain.SolverContract.Sort;
import org.eclipse.jdt.core.dom.*;
import java.util.*;

/** Integral storage through int32, with declared type retained at writes/boundaries. */
public final class PrimitiveLowerer {
    private final SourceRegistry registry;
    public PrimitiveLowerer(SourceRegistry registry) {this.registry=registry;}
    public Method lower(SourceRef methodSource) {
        ASTNode original=registry.originalForLowering(methodSource.nodeId);
        if (!(original instanceof MethodDeclaration)) throw unsupported(original);
        MethodDeclaration node=(MethodDeclaration)original;
        IMethodBinding binding=node.resolveBinding();
        if(binding==null || binding.isRecovered() || !Modifier.isStatic(binding.getModifiers()) || node.getBody()==null) throw unsupported(node);
        List<Parameter> params=new ArrayList<>();
        for(Object value:node.parameters()) {
            SingleVariableDeclaration parameter=(SingleVariableDeclaration)value;
            IVariableBinding variable=parameter.resolveBinding();
            if(variable==null || variable.isRecovered()) throw unsupported(parameter);
            params.add(new Parameter(variable.getVariableDeclaration().getKey(),parameter.getName().getIdentifier(),javaType(variable.getType())));
        }
        return new Method(binding.getKey(),binding.getDeclaringClass().getQualifiedName(),binding.getName(),javaType(binding.getReturnType()),params,statement(node.getBody()));
    }
    private Stmt statement(Statement node) {
        SourceRef ref=registry.referenceOf(node);
        if(node instanceof Block) {
            List<Stmt> children=new ArrayList<>();
            for(Object child:((Block)node).statements()) children.add(statement((Statement)child));
            return new Stmt("block",null,children,ref);
        }
        if(node instanceof ReturnStatement && ((ReturnStatement)node).getExpression()!=null)
            return new Stmt("return",expression(((ReturnStatement)node).getExpression()),List.of(),ref);
        if(node instanceof ExpressionStatement) return new Stmt("eval",expression(((ExpressionStatement)node).getExpression()),List.of(),ref);
        if(node instanceof EmptyStatement) return new Stmt("block",null,List.of(),ref);
        if(node instanceof IfStatement) {
            IfStatement branch=(IfStatement)node;
            return new Stmt("if",expression(branch.getExpression()),List.of(statement(branch.getThenStatement()),
                    branch.getElseStatement()==null?new Stmt("block",null,List.of(),ref.derived("else.empty",0)):statement(branch.getElseStatement())),ref);
        }
        if(node instanceof VariableDeclarationStatement) {
            List<Stmt> children=new ArrayList<>();
            for(Object object:((VariableDeclarationStatement)node).fragments()) {
                VariableDeclarationFragment variable=(VariableDeclarationFragment)object;
                if(variable.getInitializer()==null) throw unsupported(variable);
                Sort type=sort(variable.resolveBinding().getType());
                Expr init=new Expr("assign",type,variable.resolveBinding().getVariableDeclaration().getKey(),0,
                        List.of(expression(variable.getInitializer())),registry.referenceOf(variable),javaType(variable.resolveBinding().getType()));
                children.add(new Stmt("eval",init,List.of(),registry.referenceOf(variable)));
            }
            return new Stmt("block",null,children,ref);
        }
        throw unsupported(node);
    }
    private Expr expression(Expression node) {
        SourceRef ref=registry.referenceOf(node);
        // Narrow expression values use a sign/zero-extended INT32 carrier.
        Sort type=expressionSort(node.resolveTypeBinding());
        if(node instanceof ParenthesizedExpression) return expression(((ParenthesizedExpression)node).getExpression());
        if(node instanceof CastExpression) {
            CastExpression cast=(CastExpression)node;
            ITypeBinding target=cast.getType().resolveBinding();
            if(target==null || !target.isPrimitive()) throw unsupported(node);
            String kind=target.getName();
            Expr operand=expression(cast.getExpression());
            if(kind.equals("boolean") && operand.sort==Sort.BOOL) return operand;
            if(!Set.of("int","byte","short","char","long").contains(kind) || (operand.sort!=Sort.INT32 && operand.sort!=Sort.INT64)) throw unsupported(node);
            return new Expr("cast:"+kind,type,"",0,List.of(operand),ref);
        }
        if(node instanceof NumberLiteral || node instanceof BooleanLiteral || node instanceof CharacterLiteral) {
            Object value=node.resolveConstantExpressionValue();
            if(value instanceof Character)value=(int)(Character)value;
            if(!(value instanceof Integer) && !(value instanceof Long) && !(value instanceof Boolean)) throw unsupported(node);
            return new Expr("literal",type,"",value instanceof Boolean?((Boolean)value?1:0):((Number)value).longValue(),List.of(),ref);
        }
        if(node instanceof SimpleName) return new Expr("variable",type,variable(node),0,List.of(),ref);
        if(node instanceof ConditionalExpression) {
            ConditionalExpression c=(ConditionalExpression)node;
            return new Expr("?:",type,"",0,List.of(expression(c.getExpression()),expression(c.getThenExpression()),expression(c.getElseExpression())),ref);
        }
        if(node instanceof InfixExpression) {
            InfixExpression infix=(InfixExpression)node;
            List<Expr> args=new ArrayList<>(List.of(expression(infix.getLeftOperand()),expression(infix.getRightOperand())));
            for(Object extra:infix.extendedOperands()) args.add(expression((Expression)extra));
            return new Expr(infix.getOperator().toString(),type,"",0,args,ref);
        }
        if(node instanceof PrefixExpression) {
            PrefixExpression prefix=(PrefixExpression)node;
            String op=prefix.getOperator().toString();
            if(op.equals("++")||op.equals("--")) return new Expr("pre"+op,type,variable(prefix.getOperand()),0,List.of(),ref,javaType(prefix.getOperand().resolveTypeBinding()));
            // MIN_VALUE literal's magnitude is legal only under unary minus.
            Object constant=node.resolveConstantExpressionValue();
            if((constant instanceof Integer || constant instanceof Long) && prefix.getOperand() instanceof NumberLiteral)
                return new Expr("literal",type,"",((Number)constant).longValue(),List.of(),ref);
            return new Expr("unary"+op,type,"",0,List.of(expression(prefix.getOperand())),ref);
        }
        if(node instanceof PostfixExpression) {
            PostfixExpression postfix=(PostfixExpression)node;
            return new Expr("post"+postfix.getOperator(),type,variable(postfix.getOperand()),0,List.of(),ref,javaType(postfix.getOperand().resolveTypeBinding()));
        }
        if(node instanceof Assignment) {
            Assignment assignment=(Assignment)node;
            String op=assignment.getOperator().toString();
            return new Expr(op.equals("=")?"assign":op,type,variable(assignment.getLeftHandSide()),0,List.of(expression(assignment.getRightHandSide())),ref,javaType(assignment.getLeftHandSide().resolveTypeBinding()));
        }
        throw unsupported(node);
    }
    private String variable(Expression node) {
        if(!(node instanceof SimpleName)) throw unsupported(node);
        IBinding binding=((SimpleName)node).resolveBinding();
        if(!(binding instanceof IVariableBinding) || binding.isRecovered() || ((IVariableBinding)binding).isField()) throw unsupported(node);
        return ((IVariableBinding)binding).getVariableDeclaration().getKey();
    }
    private Sort sort(ITypeBinding type) {
        return javaType(type).sort;
    }
    private JavaPrimitive javaType(ITypeBinding type) {
        if(type!=null && type.isPrimitive()) {
            for(JavaPrimitive candidate:JavaPrimitive.values())if(candidate.keyword.equals(type.getName()))return candidate;
        }
        throw new IllegalArgumentException("UNSUPPORTED_M2_TYPE: "+(type==null?"unresolved":type.getQualifiedName()));
    }
    private Sort expressionSort(ITypeBinding type) {
        if(type!=null && type.isPrimitive() && Set.of("byte","short","char").contains(type.getName())) return Sort.INT32;
        return sort(type);
    }
    private IllegalArgumentException unsupported(ASTNode node) {return new IllegalArgumentException("UNSUPPORTED_M2: "+node.getClass().getSimpleName()+" @ "+node.getStartPosition());}
}
