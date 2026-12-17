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
        if(node instanceof LabeledStatement) {
            LabeledStatement labeled=(LabeledStatement)node;
            Stmt body=statement(labeled.getBody());
            // Each declaration has its own scope/source identity. Flattening
            // labels overwrites the inner target in outer: inner: statement.
            return new Stmt("label",null,List.of(body),ref,labeled.getLabel().getIdentifier());
        }
        if(node instanceof Block) {
            List<Stmt> children=new ArrayList<>();
            for(Object child:((Block)node).statements()) children.add(statement((Statement)child));
            return new Stmt("block",null,children,ref);
        }
        if(node instanceof ReturnStatement && ((ReturnStatement)node).getExpression()!=null)
            return new Stmt("return",expression(((ReturnStatement)node).getExpression()),List.of(),ref);
        if(node instanceof ExpressionStatement) return new Stmt("eval",expression(((ExpressionStatement)node).getExpression()),List.of(),ref);
        if(node instanceof EmptyStatement) return new Stmt("block",null,List.of(),ref);
        if(node instanceof BreakStatement) {
            SimpleName label=((BreakStatement)node).getLabel();
            return new Stmt("break",null,List.of(),ref,"",label==null?"":label.getIdentifier());
        }
        if(node instanceof ContinueStatement) {
            SimpleName label=((ContinueStatement)node).getLabel();
            return new Stmt("continue",null,List.of(),ref,"",label==null?"":label.getIdentifier());
        }
        if(node instanceof WhileStatement) {
            WhileStatement loop=(WhileStatement)node;
            return new Stmt("while",expression(loop.getExpression()),List.of(statement(loop.getBody())),ref);
        }
        if(node instanceof DoStatement) {
            DoStatement loop=(DoStatement)node;
            return new Stmt("do",expression(loop.getExpression()),List.of(statement(loop.getBody())),ref);
        }
        if(node instanceof ForStatement) {
            ForStatement loop=(ForStatement)node;List<Stmt> initializers=new ArrayList<>(),updates=new ArrayList<>();
            for(Object value:loop.initializers())initializers.add(expressionStatement((Expression)value));
            for(Object value:loop.updaters())updates.add(expressionStatement((Expression)value));
            Expr condition=loop.getExpression()==null?new Expr("literal",Sort.BOOL,"",1,List.of(),ref.derived("for.condition.true",0)):
                expression(loop.getExpression());
            return new Stmt("for",condition,List.of(new Stmt("block",null,initializers,ref.derived("for.init",0)),
                statement(loop.getBody()),new Stmt("block",null,updates,ref.derived("for.update",0))),ref);
        }
        if(node instanceof SwitchStatement) {
            SwitchStatement sw=(SwitchStatement)node;
            ITypeBinding selector=sw.getExpression().resolveTypeBinding();
            if(selector==null || !selector.isPrimitive())throw referenceUnsupported(sw.getExpression());
            if(!Set.of("byte","short","char","int").contains(selector.getName()))throw unsupported(node);
            List<Stmt> children=new ArrayList<>();
            for(Object item:sw.statements()) {
                if(item instanceof SwitchCase) {
                    SwitchCase label=(SwitchCase)item;
                    // The frontend is pinned to AST.JLS11: do not call JLS14-only APIs.
                    Expr value=null;
                    if(!label.isDefault()) {
                        Expression constant=label.getExpression();
                        Object bits=constant.resolveConstantExpressionValue();
                        if(bits instanceof Character)bits=(int)(Character)bits;
                        if(!(bits instanceof Integer) && !(bits instanceof Byte) && !(bits instanceof Short))throw unsupported(label);
                        value=new Expr("literal",Sort.INT32,"",((Number)bits).longValue(),List.of(),registry.referenceOf(constant));
                    }
                    children.add(new Stmt("case",value,List.of(),registry.referenceOf(label)));
                } else children.add(statement((Statement)item));
            }
            return new Stmt("switch",expression(sw.getExpression()),children,ref);
        }
        if(node instanceof IfStatement) {
            IfStatement branch=(IfStatement)node;
            return new Stmt("if",expression(branch.getExpression()),List.of(statement(branch.getThenStatement()),
                    branch.getElseStatement()==null?new Stmt("block",null,List.of(),ref.derived("else.empty",0)):statement(branch.getElseStatement())),ref);
        }
        if(node instanceof VariableDeclarationStatement) {
            return declarations(((VariableDeclarationStatement)node).fragments(),ref);
        }
        throw unsupported(node);
    }
    private Stmt expressionStatement(Expression expression) {
        if(expression instanceof VariableDeclarationExpression)
            return declarations(((VariableDeclarationExpression)expression).fragments(),registry.referenceOf(expression));
        return new Stmt("eval",expression(expression),List.of(),registry.referenceOf(expression));
    }
    private Stmt declarations(List<?> fragments,SourceRef source) {
        List<Stmt> children=new ArrayList<>();
        for(Object object:fragments) {
            VariableDeclarationFragment variable=(VariableDeclarationFragment)object;
            IVariableBinding binding=variable.resolveBinding();
            if(binding==null || binding.isRecovered())throw unsupported(variable);
            JavaPrimitive type=javaType(binding.getType());
            SourceRef ref=registry.referenceOf(variable);
            if(variable.getInitializer()==null) {
                // A local declaration has no Java default value. Retain the
                // binding and source, and clear it on each dynamic declaration.
                Expr local=new Expr("declare",type.sort,binding.getVariableDeclaration().getKey(),0,List.of(),ref,type);
                children.add(new Stmt("declare",local,List.of(),ref));
                continue;
            }
            Expr init=new Expr("assign",type.sort,binding.getVariableDeclaration().getKey(),0,
                    List.of(expression(variable.getInitializer())),ref,type);
            children.add(new Stmt("eval",init,List.of(),ref));
        }
        return new Stmt("block",null,children,source);
    }
    private Expr expression(Expression node) {
        SourceRef ref=registry.referenceOf(node);
        if(node instanceof NullLiteral || (node.resolveTypeBinding()!=null && !node.resolveTypeBinding().isPrimitive()))
            throw referenceUnsupported(node);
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
        if(type!=null && !type.isPrimitive())throw new IllegalArgumentException("UNSUPPORTED_OBJECT_NULL: "+type.getQualifiedName()+"; reference execution deferred");
        throw new IllegalArgumentException("UNSUPPORTED_M2_TYPE: "+(type==null?"unresolved":type.getQualifiedName()));
    }
    private Sort expressionSort(ITypeBinding type) {
        if(type!=null && type.isPrimitive() && Set.of("byte","short","char").contains(type.getName())) return Sort.INT32;
        return sort(type);
    }
    private IllegalArgumentException unsupported(ASTNode node) {return new IllegalArgumentException("UNSUPPORTED_M2: "+node.getClass().getSimpleName()+" @ "+node.getStartPosition());}
    private IllegalArgumentException referenceUnsupported(ASTNode node) {
        return new IllegalArgumentException("UNSUPPORTED_OBJECT_NULL: "+node.getClass().getSimpleName()+" @ "+node.getStartPosition()+"; reference execution deferred");
    }
}
