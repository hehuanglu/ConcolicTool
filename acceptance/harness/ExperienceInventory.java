package jcat.frontend;

import jcat.domain.*;
import jcat.domain.Semantics.*;
import java.nio.file.*;
import java.util.*;
import org.eclipse.jdt.core.dom.*;
import org.eclipse.jdt.core.compiler.IProblem;

/** Read-only batch AST/binding survey. Does not invoke benchmark methods. */
public final class ExperienceInventory {
    static Map<String,Object> obj(Object... pairs) {
        Map<String,Object> m=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2)m.put((String)pairs[i],pairs[i+1]);return m;
    }
    static String type(ITypeBinding b){return b==null?"UNRESOLVED":b.getQualifiedName();}
    static String descriptor(ITypeBinding b) {
        if(b==null)return "?";b=b.getErasure();
        if(b.isArray())return "[".repeat(b.getDimensions())+descriptor(b.getElementType());
        if(b.isPrimitive())return Map.of("void","V","boolean","Z","byte","B","short","S","char","C","int","I","long","J","float","F","double","D").get(b.getName());
        return b.getBinaryName()==null?"?":"L"+b.getBinaryName().replace('.','/')+";";
    }
    static Map<String,Object> binding(IMethodBinding b) {
        if(b==null)return obj("resolved",false);
        IMethodBinding d=b.getMethodDeclaration();String desc="(";
        for(ITypeBinding t:d.getParameterTypes())desc+=descriptor(t);desc+=")"+(d.isConstructor()?"V":descriptor(d.getReturnType()));
        return obj("resolved",!b.isRecovered()&&!d.getDeclaringClass().isRecovered(),"bindingId",d.getKey(),
            "owner",type(d.getDeclaringClass().getErasure()),"name",d.isConstructor()?"<init>":d.getName(),"descriptor",desc,
            "selector",type(d.getDeclaringClass().getErasure())+"#"+(d.isConstructor()?"<init>":d.getName())+desc,
            "static",Modifier.isStatic(d.getModifiers()),"modifiers",d.getModifiers(),"return",type(b.getReturnType()),
            "params",Arrays.stream(b.getParameterTypes()).map(ExperienceInventory::type).toArray());
    }
    static Map<String,Object> span(ASTNode n,CompilationUnit u){return obj("start",n.getStartPosition(),"length",n.getLength(),"line",u.getLineNumber(n.getStartPosition()),"astKind",n.getClass().getSimpleName());}
    static Map<String,Object> field(IVariableBinding b) {
        boolean constant=b.getConstantValue()!=null && b.getType().isPrimitive();
        return obj("bindingId",b.getVariableDeclaration().getKey(),"owner",type(b.getDeclaringClass()),"name",b.getName(),
            "type",type(b.getType()),"static",Modifier.isStatic(b.getModifiers()),"final",Modifier.isFinal(b.getModifiers()),
            "kind",constant?"PRIMITIVE_COMPILE_TIME_CONSTANT":Modifier.isStatic(b.getModifiers())?"STATIC_STATE":"INSTANCE_STATE",
            "constantValue",b.getConstantValue());
    }
    static boolean sameMethod(ASTNode n,MethodDeclaration m) {
        for(ASTNode p=n.getParent();p!=null;p=p.getParent())if(p instanceof MethodDeclaration)return p==m;return false;
    }
    static Object expected(Expression e) {
        ASTNode p=e.getParent();
        if(p instanceof VariableDeclarationFragment && ((VariableDeclarationFragment)p).getInitializer()==e) {
            IVariableBinding b=((VariableDeclarationFragment)p).resolveBinding();return obj("context","INITIALIZATION","targetType",b==null?"UNRESOLVED":type(b.getType()));
        }
        if(p instanceof Assignment && ((Assignment)p).getRightHandSide()==e)return obj("context","ASSIGNMENT","targetType",type(((Assignment)p).getLeftHandSide().resolveTypeBinding()));
        if(p instanceof ReturnStatement) {
            ASTNode q=p;while(q!=null && !(q instanceof MethodDeclaration))q=q.getParent();
            IMethodBinding b=q==null?null:((MethodDeclaration)q).resolveBinding();return obj("context","RETURN","targetType",b==null?"UNRESOLVED":type(b.getReturnType()));
        }
        if(p instanceof MethodInvocation) {
            IMethodBinding b=((MethodInvocation)p).resolveMethodBinding();int i=((MethodInvocation)p).arguments().indexOf(e);
            if(i>=0)return obj("context","INVOCATION_ARGUMENT","ordinal",i,"targetType",b==null||i>=b.getParameterTypes().length?"UNRESOLVED_OR_VARARGS":type(b.getParameterTypes()[i]));
            return obj("context","RECEIVER","targetType",type(e.resolveTypeBinding()));
        }
        if(p instanceof ConditionalExpression)return obj("context","CONDITIONAL","targetType",type(((ConditionalExpression)p).resolveTypeBinding()));
        if(p instanceof CastExpression)return obj("context","CAST","targetType",type(((CastExpression)p).getType().resolveBinding()));
        return obj("context",p==null?"NONE":p.getClass().getSimpleName(),"targetType",p instanceof Expression?type(((Expression)p).resolveTypeBinding()):"CONTROL_OR_STATEMENT");
    }
    static String json(Object x) {
        if(x==null)return "null";
        if(x instanceof Boolean||x instanceof Number)return x.toString();
        if(x instanceof Character)x=x.toString();
        if(x instanceof String) {StringBuilder s=new StringBuilder("\"");for(char c:((String)x).toCharArray()) {
            if(c=='"'||c=='\\')s.append('\\').append(c);else if(c<32||Character.isSurrogate(c))s.append(String.format("\\u%04x",(int)c));else s.append(c);
        }return s.append('"').toString();}
        if(x instanceof Map) {List<String>s=new ArrayList<>();((Map<?,?>)x).forEach((k,v)->s.add(json(k)+":"+json(v)));return "{"+String.join(",",s)+"}";}
        if(x instanceof Collection) {List<String>s=new ArrayList<>();for(Object v:(Collection<?>)x)s.add(json(v));return "["+String.join(",",s)+"]";}
        if(x instanceof Object[])return json(Arrays.asList((Object[])x));throw new IllegalArgumentException(x.getClass().toString());
    }
    public static void main(String[] args)throws Exception {
        Path project=Paths.get(args[0]),root=Paths.get(args[1]),out=Paths.get(args[2]);Files.createDirectory(out);
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(root),List.of()),out.resolve("snapshot"));
        Map<String,CompilationUnit> units=new TreeMap<>();
        for(SourceRef s:f.index.sources.values()) {ASTNode n=f.registry.originalForLowering(s.nodeId);if(n instanceof CompilationUnit)units.put(s.fileId,(CompilationUnit)n);}
        List<Object> files=new ArrayList<>();
        for(Map.Entry<String,CompilationUnit> item:units.entrySet()) {
            CompilationUnit u=item.getValue();List<Object> methods=new ArrayList<>(),fields=new ArrayList<>(),init=new ArrayList<>(),problems=new ArrayList<>();
            for(IProblem p:u.getProblems())if(p.isError())problems.add(obj("id",p.getID(),"message",p.getMessage(),"start",p.getSourceStart(),"end",p.getSourceEnd(),"line",p.getSourceLineNumber()));
            u.accept(new ASTVisitor(){
                public boolean visit(VariableDeclarationFragment n){IVariableBinding b=n.resolveBinding();if(b!=null && b.isField()) {
                    Map<String,Object> r=field(b);r.putAll(span(n,u));r.put("initializer",n.getInitializer()==null?null:n.getInitializer().toString());
                    List<Object> calls=new ArrayList<>();if(n.getInitializer()!=null)n.getInitializer().accept(new ASTVisitor(){public boolean visit(MethodInvocation a){calls.add(binding(a.resolveMethodBinding()));return true;} public boolean visit(ClassInstanceCreation a){calls.add(binding(a.resolveConstructorBinding()));return true;}});r.put("initializerCalls",calls);fields.add(r);
                }return true;}
                public boolean visit(Initializer n){init.add(obj("static",Modifier.isStatic(n.getModifiers()),"span",span(n,u),"source",n.toString()));return true;}
                public boolean visit(MethodDeclaration m) {
                    Map<String,Object> row=binding(m.resolveBinding());row.putAll(span(m,u));row.put("constructor",m.isConstructor());row.put("hasBody",m.getBody()!=null);
                    List<Object> declarations=new ArrayList<>(),conversions=new ArrayList<>(),calls=new ArrayList<>(),uses=new ArrayList<>();Map<String,Integer> syntax=new TreeMap<>();
                    m.accept(new ASTVisitor(){
                        public boolean visit(MethodDeclaration n){return n==m;}
                        public void preVisit(ASTNode n){if(!sameMethod(n,m))return;syntax.merge(n.getClass().getSimpleName(),1,Integer::sum);
                            if(n instanceof Expression){Map<String,Object> r=span(n,u);r.put("actualType",type(((Expression)n).resolveTypeBinding()));r.put("context",expected((Expression)n));conversions.add(r);}}
                        public boolean visit(VariableDeclarationFragment n){IVariableBinding b=n.resolveBinding();if(b!=null && !b.isField())declarations.add(obj("bindingId",b.getKey(),"type",type(b.getType()),"span",span(n,u)));return true;}
                        public boolean visit(SingleVariableDeclaration n){IVariableBinding b=n.resolveBinding();declarations.add(obj("bindingId",b==null?null:b.getKey(),"type",b==null?"UNRESOLVED":type(b.getType()),"span",span(n,u)));return true;}
                        public boolean visit(SimpleName n){IBinding b=n.resolveBinding();if(b instanceof IVariableBinding && ((IVariableBinding)b).isField()) {
                            Map<String,Object> r=field((IVariableBinding)b);r.putAll(span(n,u));ASTNode p=n.getParent();
                            r.put("qualification",p instanceof QualifiedName?((QualifiedName)p).getQualifier().toString():p instanceof FieldAccess?((FieldAccess)p).getExpression().toString():"IMPLICIT");
                            ASTNode access=p instanceof QualifiedName||p instanceof FieldAccess?p:n;ASTNode q=access.getParent();
                            r.put("access",q instanceof Assignment&&((Assignment)q).getLeftHandSide()==access?((Assignment)q).getOperator().toString().equals("=")?"WRITE":"READ_WRITE":q instanceof PrefixExpression||q instanceof PostfixExpression?"READ_WRITE":"READ");uses.add(r);
                        }return true;}
                        public boolean visit(MethodInvocation n) {
                            Map<String,Object> r=binding(n.resolveMethodBinding());r.putAll(span(n,u));r.put("receiver",n.getExpression()==null?"IMPLICIT_THIS":n.getExpression().toString());
                            r.put("receiverType",n.getExpression()==null?null:type(n.getExpression().resolveTypeBinding()));
                            r.put("qualificationKind",n.getExpression()==null?"IMPLICIT":n.getExpression() instanceof Name && ((Name)n.getExpression()).resolveBinding() instanceof ITypeBinding?"TYPE":"EXPRESSION");
                            r.put("argumentTypes",n.arguments().stream().map(a->type(((Expression)a).resolveTypeBinding())).toArray());
                            r.put("occurrence",calls.size());r.put("orderContract","receiver then arguments left-to-right; runtime nested argument order; short-circuit conditional");
                            try {TypedInvoke call=f.registry.invocationForLowering(f.registry.referenceOf(n).nodeId);r.put("kind",call.kind.toString());r.put("model",new LibraryRegistry().resolve(call).toString());}
                            catch(Exception e){r.put("model","UNSUPPORTED");r.put("diagnostic",e.getMessage());}calls.add(r);return true;
                        }
                        public boolean visit(ClassInstanceCreation n){Map<String,Object> r=binding(n.resolveConstructorBinding());r.putAll(span(n,u));r.put("model","UNSUPPORTED_CONSTRUCTOR");calls.add(r);return true;}
                        public boolean visit(SuperMethodInvocation n){Map<String,Object> r=binding(n.resolveMethodBinding());r.putAll(span(n,u));r.put("model","UNSUPPORTED_SUPER");calls.add(r);return true;}
                    });
                    row.put("declarations",declarations);row.put("conversions",conversions);row.put("calls",calls);row.put("fieldUses",uses);row.put("syntax",syntax);
                    try {
                        if(m.isConstructor())throw new IllegalArgumentException("CONSTRUCTOR_NOT_ENTRY");
                        PrimitiveIr.Method lowered=new PrimitiveLowerer(f.registry).lower(f.registry.referenceOf(m));row.put("lowering","SUPPORTED");
                        Map<String,Object> goals=new LinkedHashMap<>();
                        for(ControlFlowGraph.Coverage mode:ControlFlowGraph.Coverage.values()) {
                            ControlFlowGraph g=ControlFlowGraph.build(lowered,mode);List<String> edges=new ArrayList<>(),conditions=new ArrayList<>();
                            for(ControlFlowGraph.Node node:g.nodes.values())for(ControlFlowGraph.Edge e:node.edges)if(e.coverageGoal())edges.add(e.id);
                            for(ControlFlowGraph.DecisionGroup d:g.decisionGroups.values())for(String condition:d.conditions)conditions.add(d.id+"\t"+condition);
                            goals.put(mode.toString(),obj("edgeGoalIds",edges,"conditionGoalIds",conditions,"canonical",g.canonical()));
                        }row.put("goals",goals);
                    }catch(Exception e){row.put("lowering","UNSUPPORTED");row.put("loweringDiagnostic",e.toString());}
                    methods.add(row);return true;
                }
            });
            files.add(obj("file",item.getKey(),"package",u.getPackage()==null?"":u.getPackage().getName().toString(),"problems",problems,"fields",fields,"initializers",init,"methods",methods));
        }
        List<Object> diagnostics=new ArrayList<>();for(Diagnostic d:f.index.diagnostics)diagnostics.add(obj("code",d.code,"message",d.message,"file",d.source==null?null:d.source.fileId,"nodeId",d.source==null?null:d.source.nodeId));
        Files.writeString(out.resolve("inventory.json"),json(obj("schemaVersion",1,"revision","experience-binding-matrix-v1","snapshotId",f.index.snapshotId,"files",files,"frontendDiagnostics",diagnostics)),StandardOpenOption.CREATE_NEW);
        System.out.println("AST_BINDING_SURVEY files="+files.size());
    }
}
