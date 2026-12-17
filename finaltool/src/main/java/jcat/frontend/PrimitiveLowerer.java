package jcat.frontend;

import jcat.domain.PrimitiveIr.*;
import jcat.domain.JavaPrimitive;
import jcat.domain.JavaValueType;
import jcat.domain.ValueGraph;
import jcat.domain.LibraryRegistry;
import jcat.domain.BoxedRecord;
import jcat.domain.Semantics;
import jcat.domain.TargetExceptions;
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
        if(binding==null || binding.isRecovered() || node.getBody()==null) throw unsupported(node);
        boolean isStatic=Modifier.isStatic(binding.getModifiers());
        if(!isStatic) {
            if(Modifier.isPrivate(binding.getModifiers()) || Modifier.isAbstract(binding.getDeclaringClass().getModifiers())
                    || binding.getDeclaringClass().isInterface()
                    || binding.getDeclaringClass().isNested() && !Modifier.isStatic(binding.getDeclaringClass().getModifiers()))
                throw new IllegalArgumentException("INSTANCE_ACCESS_UNSUPPORTED");
            ASTNode owner=node.getParent();
            if(!(owner instanceof TypeDeclaration))throw new IllegalArgumentException("INSTANCE_OWNER_UNSUPPORTED");
            TypeDeclaration type=(TypeDeclaration)owner;
            boolean hasConstructor=false, accessibleNoArg=false;
            for(MethodDeclaration candidate:type.getMethods())if(candidate.isConstructor()) {
                hasConstructor=true;
                if(candidate.parameters().isEmpty() && !Modifier.isPrivate(candidate.getModifiers())) accessibleNoArg=true;
            }
            if(hasConstructor && !accessibleNoArg)throw new IllegalArgumentException("INSTANCE_CONSTRUCTOR_UNSUPPORTED: accessible no-arg constructor required");
        }
        List<Parameter> params=new ArrayList<>();
        for(Object value:node.parameters()) {
            SingleVariableDeclaration parameter=(SingleVariableDeclaration)value;
            IVariableBinding variable=parameter.resolveBinding();
            if(variable==null || variable.isRecovered()) throw unsupported(parameter);
            if(variable.getType().getQualifiedName().equals("java.lang.CharSequence"))
                throw new IllegalArgumentException("UNSUPPORTED_CHAR_SEQUENCE_INPUT");
            params.add(new Parameter(variable.getVariableDeclaration().getKey(),parameter.getName().getIdentifier(),javaType(variable.getType())));
        }
        boolean isVoid=binding.getReturnType().isPrimitive() && binding.getReturnType().getName().equals("void");
        return new Method(binding.getKey(),binding.getDeclaringClass().getQualifiedName(),binding.getName(),
            binding.getDeclaringClass().getPackage().getName(),isStatic,isVoid,
            isVoid?JavaValueType.of(JavaPrimitive.INT):javaType(binding.getReturnType()),params,statement(node.getBody()),jcat.domain.ExecutionBounds.reviewed(binding.getKey(),registry.sourceHash(methodSource)));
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
        if(node instanceof ReturnStatement) {
            Expression value=((ReturnStatement)node).getExpression();
            return new Stmt("return",value==null?new Expr("literal",Sort.INT32,"",0,List.of(),ref.derived("void-return",0)):expression(value),List.of(),ref);
        }
        if(node instanceof ThrowStatement) return throwStatement((ThrowStatement)node,ref);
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
            return new Stmt("while",primitiveExpression(loop.getExpression()),List.of(statement(loop.getBody())),ref);
        }
        if(node instanceof DoStatement) {
            DoStatement loop=(DoStatement)node;
            return new Stmt("do",primitiveExpression(loop.getExpression()),List.of(statement(loop.getBody())),ref);
        }
        if(node instanceof ForStatement) {
            ForStatement loop=(ForStatement)node;List<Stmt> initializers=new ArrayList<>(),updates=new ArrayList<>();
            for(Object value:loop.initializers())initializers.add(expressionStatement((Expression)value));
            for(Object value:loop.updaters())updates.add(expressionStatement((Expression)value));
            Expr condition=loop.getExpression()==null?new Expr("literal",Sort.BOOL,"",1,List.of(),ref.derived("for.condition.true",0)):
                primitiveExpression(loop.getExpression());
            return new Stmt("for",condition,List.of(new Stmt("block",null,initializers,ref.derived("for.init",0)),
                statement(loop.getBody()),new Stmt("block",null,updates,ref.derived("for.update",0))),ref);
        }
        if(node instanceof EnhancedForStatement) return arrayFor((EnhancedForStatement)node,ref);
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
            return new Stmt("if",primitiveExpression(branch.getExpression()),List.of(statement(branch.getThenStatement()),
                    branch.getElseStatement()==null?new Stmt("block",null,List.of(),ref.derived("else.empty",0)):statement(branch.getElseStatement())),ref);
        }
        if(node instanceof VariableDeclarationStatement) {
            return declarations(((VariableDeclarationStatement)node).fragments(),ref);
        }
        throw unsupported(node);
    }
    private Stmt throwStatement(ThrowStatement node,SourceRef ref) {
        Expression operand=node.getExpression();
        while(operand instanceof ParenthesizedExpression)
            operand=((ParenthesizedExpression)operand).getExpression();

        String type;
        List<Expr> arguments=List.of();
        if(operand instanceof NullLiteral) {
            type="java.lang.NullPointerException";
        } else if(operand instanceof ClassInstanceCreation) {
            ClassInstanceCreation creation=(ClassInstanceCreation)operand;
            IMethodBinding constructor=creation.resolveConstructorBinding();
            if(constructor==null || constructor.isRecovered() || creation.getAnonymousClassDeclaration()!=null
                    || creation.getExpression()!=null)throw unsupported(node);

            type=constructor.getDeclaringClass().getQualifiedName();
            ITypeBinding[] parameters=constructor.getParameterTypes();
            if(!TargetExceptions.supports(type) || constructor.isVarargs() || parameters.length>1
                    || (parameters.length==1 && !parameters[0].getQualifiedName().equals("java.lang.String")))
                throw unsupported(node);

            if(parameters.length==1)
                arguments=List.of(expression((Expression)creation.arguments().get(0)));
        } else throw unsupported(node);

        Expr abrupt=new Expr("throw",Sort.INT32,type,0,arguments,registry.referenceOf(operand));
        return new Stmt("throw",abrupt,List.of(),ref);
    }
    private Stmt arrayFor(EnhancedForStatement loop,SourceRef ref) {
        Expression iterable=loop.getExpression();
        ITypeBinding arrayBinding=iterable.resolveTypeBinding();
        if(arrayBinding==null || arrayBinding.isRecovered() || !arrayBinding.isArray())throw unsupported(loop);
        SingleVariableDeclaration parameter=loop.getParameter();
        IVariableBinding binding=parameter.resolveBinding();
        if(binding==null || binding.isRecovered())throw unsupported(parameter);

        JavaValueType arrayType=javaType(arrayBinding);
        JavaValueType componentType=javaType(arrayBinding.getComponentType());
        JavaValueType variableType=javaType(binding.getType());
        SourceRef captureRef=ref.derived("foreach.capture",0);
        SourceRef indexRef=ref.derived("foreach.index",0);
        SourceRef conditionRef=ref.derived("foreach.condition",0);
        SourceRef elementRef=registry.referenceOf(parameter).derived("foreach.element",0);
        SourceRef updateRef=ref.derived("foreach.advance",0);

        // JLS 14.14.2 captures the array reference once. The basic-for CFG
        // keeps the label on the loop and sends continue through the update.
        Expr capture=new Expr("assign",Sort.REFERENCE,captureRef.nodeId,0,List.of(expression(iterable)),captureRef,arrayType);
        Expr zero=new Expr("literal",Sort.INT32,"",0,List.of(),indexRef.derived("zero",0));
        Expr indexInit=new Expr("assign",Sort.INT32,indexRef.nodeId,0,List.of(zero),indexRef);
        Stmt init=new Stmt("block",null,List.of(new Stmt("eval",capture,List.of(),captureRef),
            new Stmt("eval",indexInit,List.of(),indexRef)),ref.derived("for.init",0));

        Expr array=new Expr("variable",Sort.REFERENCE,captureRef.nodeId,0,List.of(),conditionRef.derived("array",0),arrayType);
        Expr index=new Expr("variable",Sort.INT32,indexRef.nodeId,0,List.of(),conditionRef.derived("index",0));
        Expr length=new Expr("array-length",Sort.INT32,"",0,List.of(array),conditionRef.derived("length",0));
        Expr condition=new Expr("<",Sort.BOOL,"",0,List.of(index,length),conditionRef);

        Expr readArray=new Expr("variable",Sort.REFERENCE,captureRef.nodeId,0,List.of(),elementRef.derived("array",0),arrayType);
        Expr readIndex=new Expr("variable",Sort.INT32,indexRef.nodeId,0,List.of(),elementRef.derived("index",0));
        Expr read=new Expr("array-read",componentType.sort,"",0,List.of(readArray,readIndex),elementRef.derived("read",0),componentType);
        Expr bind=new Expr("assign",variableType.sort,binding.getVariableDeclaration().getKey(),0,List.of(read),elementRef,variableType);
        Stmt body=new Stmt("block",null,List.of(new Stmt("eval",bind,List.of(),elementRef),
            statement(loop.getBody())),ref.derived("foreach.body",0));
        Expr increment=new Expr("post++",Sort.INT32,indexRef.nodeId,0,List.of(),updateRef);
        Stmt update=new Stmt("eval",increment,List.of(),updateRef);
        return new Stmt("for",condition,List.of(init,body,update),ref);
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
            JavaValueType type=javaType(binding.getType());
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
        if(node instanceof NullLiteral)return new Expr("null",Sort.REFERENCE,"",0,List.of(),ref,JavaValueType.reference("java.lang.Object"));
        if(node instanceof StringLiteral)return new Expr("string-literal",Sort.REFERENCE,((StringLiteral)node).getLiteralValue(),0,List.of(),ref,JavaValueType.reference("java.lang.String"));
        if(node instanceof MethodInvocation) {
            MethodInvocation invoke=(MethodInvocation)node;
            Semantics.TypedInvoke call=registry.invocationForLowering(ref.nodeId);
            LibraryRegistry.Model model=new LibraryRegistry().resolve(call);
            List<Expr> arguments=new ArrayList<>();
            if(call.method.isStatic) {
                Expression qualifier=invoke.getExpression();
                if(qualifier!=null && (!(qualifier instanceof Name) || !(((Name)qualifier).resolveBinding() instanceof ITypeBinding)))
                    throw new IllegalArgumentException("UNSUPPORTED_STATIC_QUALIFIER: expression evaluation not implemented");
            } else arguments.add(expression(invoke.getExpression()));
            ITypeBinding[] parameterTypes=invoke.resolveMethodBinding().getParameterTypes();int i=0;
            for(Object argument:invoke.arguments()) {
                Expression input=(Expression)argument;
                ITypeBinding target=parameterTypes[i++];
                if(model==LibraryRegistry.Model.STRING_CONTAINS) {
                    ITypeBinding inputType=input.resolveTypeBinding();
                    if(inputType==null || (!inputType.isNullType() && !inputType.getQualifiedName().equals("java.lang.String")))
                        throw new IllegalArgumentException("UNSUPPORTED_STRING_CONTAINS_ARGUMENT: expected String or null");
                    arguments.add(expression(input));
                    continue;
                }
                Expr operand=expression(input);
                arguments.add(convertExpression(operand,target.getQualifiedName().equals("java.lang.Object")?JavaValueType.reference("java.lang.Object"):javaType(target)));
            }
            JavaValueType valueType=javaType(node.resolveTypeBinding());
            return new Expr("lib:"+model,valueType.sort,call.method.owner,0,arguments,ref,valueType);
        }
        if(node instanceof ArrayCreation) {
            ArrayCreation creation=(ArrayCreation)node;
            ITypeBinding arrayType=node.resolveTypeBinding();
            JavaValueType arrayValue=javaType(arrayType);
            if(!arrayValue.reference() || !arrayValue.keyword.endsWith("[]"))throw unsupported(node);
            if(creation.getInitializer()!=null)return expression(creation.getInitializer());
            List<Expr> dimensions=new ArrayList<>();
            for(Object size:creation.dimensions())dimensions.add(expression((Expression)size));
            return new Expr("array-new",Sort.REFERENCE,"",0,dimensions,ref,arrayValue);
        }
        if(node instanceof ArrayInitializer) {
            JavaValueType arrayValue=javaType(node.resolveTypeBinding());
            if(!arrayValue.reference() || !arrayValue.keyword.endsWith("[]"))throw unsupported(node);
            List<Expr> items=new ArrayList<>();
            for(Object item:((ArrayInitializer)node).expressions())items.add(expression((Expression)item));
            return new Expr("array-init",Sort.REFERENCE,"",0,items,ref,arrayValue);
        }
        if(node instanceof ArrayAccess) {
            ArrayAccess array=(ArrayAccess)node;JavaValueType component=javaType(node.resolveTypeBinding());
            return new Expr("array-read",component.sort,"",0,List.of(expression(array.getArray()),expression(array.getIndex())),ref,component);
        }
        if(node instanceof QualifiedName && ((QualifiedName)node).getName().getIdentifier().equals("length") &&
                ((QualifiedName)node).getQualifier().resolveTypeBinding()!=null && ((QualifiedName)node).getQualifier().resolveTypeBinding().isArray())
            return new Expr("array-length",Sort.INT32,"",0,List.of(expression(((QualifiedName)node).getQualifier())),ref);
        if(node instanceof FieldAccess && ((FieldAccess)node).getName().getIdentifier().equals("length") &&
                ((FieldAccess)node).getExpression().resolveTypeBinding()!=null && ((FieldAccess)node).getExpression().resolveTypeBinding().isArray())
            return new Expr("array-length",Sort.INT32,"",0,List.of(expression(((FieldAccess)node).getExpression())),ref);
        // Only resolved static primitive constant variables are read without
        // heap/class-initialization state. Expression qualification must still
        // evaluate under Java 11, so reject it until that capability is modeled.
        IBinding constantBinding=node instanceof Name?((Name)node).resolveBinding():
            node instanceof FieldAccess?((FieldAccess)node).resolveFieldBinding():null;
        if(constantBinding instanceof IVariableBinding && !constantBinding.isRecovered()) {
            IVariableBinding field=(IVariableBinding)constantBinding;
            Object constant=field.getConstantValue();
            if(field.isField() && field.getType().isPrimitive() && Modifier.isStatic(field.getModifiers()) && constant!=null) {
                if(node instanceof FieldAccess || node instanceof QualifiedName &&
                        !(((QualifiedName)node).getQualifier().resolveBinding() instanceof ITypeBinding))
                    throw new IllegalArgumentException("UNSUPPORTED_CONSTANT_QUALIFIER: expression evaluation not implemented");
                JavaValueType valueType=javaType(field.getType());
                long bits=constant instanceof Boolean?((Boolean)constant?1:0):constant instanceof Character?
                    (Character)constant:((Number)constant).longValue();
                return new Expr("literal",expressionSort(field.getType()),"",bits,List.of(),ref,valueType);
            }
        }
        // Narrow expression values use a sign/zero-extended INT32 carrier.
        Sort type=expressionSort(node.resolveTypeBinding());
        if(node instanceof ParenthesizedExpression) return expression(((ParenthesizedExpression)node).getExpression());
        if(node instanceof CastExpression) {
            CastExpression cast=(CastExpression)node;
            ITypeBinding target=cast.getType().resolveBinding();
            if(target==null || !target.isPrimitive()) throw unsupported(node);
            String kind=target.getName();
            Expr operand=primitiveExpression(cast.getExpression());
            if(kind.equals("boolean") && operand.sort==Sort.BOOL) return operand;
            if(!Set.of("int","byte","short","char","long").contains(kind) || (operand.sort!=Sort.INT32 && operand.sort!=Sort.INT64 && !(operand.sort==Sort.REFERENCE && BoxedRecord.supported(operand.valueType.keyword)))) throw unsupported(node);
            return new Expr("cast:"+kind,type,"",0,List.of(operand),ref);
        }
        if(node instanceof NumberLiteral || node instanceof BooleanLiteral || node instanceof CharacterLiteral) {
            Object value=node.resolveConstantExpressionValue();
            if(value instanceof Character)value=(int)(Character)value;
            if(!(value instanceof Integer) && !(value instanceof Long) && !(value instanceof Boolean)) throw unsupported(node);
            return new Expr("literal",type,"",value instanceof Boolean?((Boolean)value?1:0):((Number)value).longValue(),List.of(),ref,javaType(node.resolveTypeBinding()));
        }
        if(node instanceof SimpleName) return new Expr("variable",type,variable(node),0,List.of(),ref,javaType(node.resolveTypeBinding()));
        if(node instanceof ConditionalExpression) {
            ConditionalExpression c=(ConditionalExpression)node;
            return new Expr("?:",type,"",0,List.of(primitiveExpression(c.getExpression()),expression(c.getThenExpression()),expression(c.getElseExpression())),ref,javaType(node.resolveTypeBinding()));
        }
        if(node instanceof InfixExpression) {
            InfixExpression infix=(InfixExpression)node;
            if(Set.of("==","!=").contains(infix.getOperator().toString()) &&
                    infix.getLeftOperand().resolveConstantExpressionValue() instanceof String &&
                    infix.getRightOperand().resolveConstantExpressionValue() instanceof String) {
                // Constant String expressions are interned, unlike runtime concat.
                boolean equal=infix.getLeftOperand().resolveConstantExpressionValue().equals(infix.getRightOperand().resolveConstantExpressionValue());
                return new Expr("literal",Sort.BOOL,"",equal==infix.getOperator().toString().equals("==")?1:0,List.of(),ref);
            }
            if(type==Sort.REFERENCE && node.resolveTypeBinding().getQualifiedName().equals("java.lang.String")) {
                Object constant=node.resolveConstantExpressionValue();
                if(constant instanceof String)return new Expr("string-literal",Sort.REFERENCE,(String)constant,0,List.of(),ref,JavaValueType.reference("java.lang.String"));
                List<Expression> operands=new ArrayList<>(List.of(infix.getLeftOperand(),infix.getRightOperand()));
                for(Object extra:infix.extendedOperands())operands.add((Expression)extra);
                Expr left=expression(operands.get(0));
                for(int i=1;i<operands.size();i++) {
                    Expr right=expression(operands.get(i));
                    boolean concat=left.valueType.keyword.equals("java.lang.String") || right.valueType.keyword.equals("java.lang.String");
                    if(concat) {concatOperand(left);concatOperand(right);}
                    else if(!Set.of("char","int").contains(left.valueType.keyword) || !Set.of("char","int").contains(right.valueType.keyword))
                        throw new IllegalArgumentException("UNSUPPORTED_STRING_CONVERSION_NUMERIC_PREFIX");
                    JavaValueType result=concat?JavaValueType.reference("java.lang.String"):JavaValueType.of(JavaPrimitive.INT);
                    left=new Expr(concat?"string-concat":"+",result.sort,"",0,List.of(left,right),
                        i==operands.size()-1?ref:ref.derived("concat-left",i),result,List.of(ref.derived("operator",i)));
                }
                return left;
            }
            List<Expr> args=new ArrayList<>(List.of(expression(infix.getLeftOperand()),expression(infix.getRightOperand())));
            for(Object extra:infix.extendedOperands()) args.add(expression((Expression)extra));
            boolean refEquality=Set.of("==","!=").contains(infix.getOperator().toString()) && args.get(0).sort==Sort.REFERENCE && args.get(1).sort==Sort.REFERENCE;
            if(!refEquality)for(int i=0;i<args.size();i++)args.set(i,primitiveExpression(args.get(i)));
            return new Expr(infix.getOperator().toString(),type,"",0,args,ref);
        }
        if(node instanceof PrefixExpression) {
            PrefixExpression prefix=(PrefixExpression)node;
            String op=prefix.getOperator().toString();
            if((op.equals("++") || op.equals("--")) && javaType(prefix.getOperand().resolveTypeBinding()).reference())throw new IllegalArgumentException("UNSUPPORTED_BOXED_INCREMENT");
            if((op.equals("++") || op.equals("--")) && unparenthesize(prefix.getOperand()) instanceof ArrayAccess)
                return arrayUpdate((ArrayAccess)unparenthesize(prefix.getOperand()),"pre"+op,null,ref);
            if(op.equals("++")||op.equals("--")) return new Expr("pre"+op,type,variable(prefix.getOperand()),0,List.of(),ref,javaType(prefix.getOperand().resolveTypeBinding()));
            // MIN_VALUE literal's magnitude is legal only under unary minus.
            Object constant=node.resolveConstantExpressionValue();
            if((constant instanceof Integer || constant instanceof Long) && prefix.getOperand() instanceof NumberLiteral)
                return new Expr("literal",type,"",((Number)constant).longValue(),List.of(),ref);
            return new Expr("unary"+op,type,"",0,List.of(primitiveExpression(prefix.getOperand())),ref);
        }
        if(node instanceof PostfixExpression) {
            PostfixExpression postfix=(PostfixExpression)node;
            if(javaType(postfix.getOperand().resolveTypeBinding()).reference())throw new IllegalArgumentException("UNSUPPORTED_BOXED_INCREMENT");
            if(unparenthesize(postfix.getOperand()) instanceof ArrayAccess)
                return arrayUpdate((ArrayAccess)unparenthesize(postfix.getOperand()),"post"+postfix.getOperator(),null,ref);
            return new Expr("post"+postfix.getOperator(),type,variable(postfix.getOperand()),0,List.of(),ref,javaType(postfix.getOperand().resolveTypeBinding()));
        }
        if(node instanceof Assignment) {
            Assignment assignment=(Assignment)node;
            String op=assignment.getOperator().toString();
            JavaValueType target=javaType(assignment.getLeftHandSide().resolveTypeBinding());
            if(op.equals("+=") && target.keyword.equals("java.lang.String")) {
                Expr rhs=expression(assignment.getRightHandSide());concatOperand(rhs);
                return new Expr("string+=",Sort.REFERENCE,variable(assignment.getLeftHandSide()),0,List.of(rhs),ref,target);
            }
            if(!op.equals("=") && target.reference())throw new IllegalArgumentException("UNSUPPORTED_BOXED_COMPOUND");
            if(unparenthesize(assignment.getLeftHandSide()) instanceof ArrayAccess) {
                JavaValueType component=javaType(assignment.getLeftHandSide().resolveTypeBinding());
                ArrayAccess access=(ArrayAccess)unparenthesize(assignment.getLeftHandSide());
                if(!op.equals("="))return arrayUpdate(access,op,assignment.getRightHandSide(),ref);
                return new Expr("array-write",component.sort,"",0,List.of(expression(access.getArray()),
                    expression(access.getIndex()),expression(assignment.getRightHandSide())),ref,component);
            }
            return new Expr(op.equals("=")?"assign":op,type,variable(assignment.getLeftHandSide()),0,List.of(expression(assignment.getRightHandSide())),ref,javaType(assignment.getLeftHandSide().resolveTypeBinding()));
        }
        throw unsupported(node);
    }
    private Expression unparenthesize(Expression node) {
        while(node instanceof ParenthesizedExpression)node=((ParenthesizedExpression)node).getExpression();
        return node;
    }
    private Expr arrayUpdate(ArrayAccess access,String op,Expression rhs,SourceRef ref) {
        JavaValueType component=javaType(access.resolveTypeBinding());
        List<Expr> args=new ArrayList<>(List.of(expression(access.getArray()),expression(access.getIndex())));
        if(rhs!=null)args.add(expression(rhs));
        return new Expr("array-update:"+op,component.sort,"",0,args,ref,component);
    }
    private void concatOperand(Expr operand) {
        if(!Set.of("java.lang.String","char","int").contains(operand.valueType.keyword) && !operand.op.equals("null"))
            throw new IllegalArgumentException("UNSUPPORTED_STRING_CONVERSION: "+operand.valueType.keyword);
    }
    private Expr primitiveExpression(Expression node) {return primitiveExpression(expression(node));}
    private Expr primitiveExpression(Expr operand) {
        return operand.sort==Sort.REFERENCE && BoxedRecord.supported(operand.valueType.keyword)?
            convertExpression(operand,JavaValueType.of(BoxedRecord.primitive(operand.valueType.keyword))):operand;
    }
    private Expr convertExpression(Expr operand,JavaValueType target) {
        if(target.keyword.equals("java.lang.Object") && operand.sort!=Sort.REFERENCE)
            target=JavaValueType.reference(BoxedRecord.wrapper(operand.valueType.primitive));
        if(operand.valueType.keyword.equals(target.keyword))return operand;
        return new Expr("convert",target.sort,"",0,List.of(operand),operand.source.derived("conversion",0),target);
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
    private JavaValueType javaType(ITypeBinding type) {
        if(type!=null && type.isPrimitive()) {
            for(JavaPrimitive candidate:JavaPrimitive.values())if(candidate.keyword.equals(type.getName()))return JavaValueType.of(candidate);
        }
        if(type!=null && !type.isRecovered() && !type.isPrimitive()) {
            String name=type.getQualifiedName();
            if(name.equals("java.lang.String") || name.equals("java.lang.CharSequence") ||
                    BoxedRecord.supported(name) || name.equals("java.util.List<java.lang.Integer>"))return JavaValueType.reference(name);
            if(type.isArray() && ValueGraph.supportsArray(name))return JavaValueType.reference(name);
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
