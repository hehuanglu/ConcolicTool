package jcat.frontend;
import jcat.domain.*;
import jcat.domain.Semantics.*;
import java.nio.file.*;
import java.util.*;
import org.eclipse.jdt.core.dom.*;

/** Supplemental resolved receiver/argument identities and initialization boundaries. */
public final class ExperienceReceiverAudit {
    static Map<String,Object> reference(Expression e,SourceRegistry registry) {
        if(e==null)return ExperienceInventory.obj("kind","IMPLICIT_THIS_OR_ABSENT_STATIC_QUALIFIER","runtimeProof","NOT_CLAIMED");
        SourceRef s=registry.referenceOf(e);IBinding b=e instanceof Name?((Name)e).resolveBinding():null;
        return ExperienceInventory.obj("expressionId",s.nodeId,"start",s.start,"length",s.length,"astKind",e.getClass().getSimpleName(),
            "resolvedType",ExperienceInventory.type(e.resolveTypeBinding()),"bindingId",b==null?null:b.getKey(),
            "bindingKind",b==null?"EXPRESSION":b instanceof IVariableBinding?"VARIABLE":b instanceof ITypeBinding?"TYPE":"OTHER",
            "resolved",e.resolveTypeBinding()!=null && !e.resolveTypeBinding().isRecovered() && (b==null||!b.isRecovered()));
    }
    static Map<String,Object> value(ValueRef v){return v==null?null:ExperienceInventory.obj("expressionId",v.expressionId,"bindingId",v.bindingId,"type",v.type);}
    public static void main(String[] args)throws Exception {
        Path project=Paths.get(args[0]),source=Paths.get(args[1]),out=Paths.get(args[2]);Files.createDirectory(out);
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),out.resolve("snapshot"));
        Map<String,CompilationUnit> units=new TreeMap<>();
        for(SourceRef s:f.index.sources.values()){ASTNode n=f.registry.originalForLowering(s.nodeId);if(n instanceof CompilationUnit)units.put(s.fileId,(CompilationUnit)n);}
        List<Object> calls=new ArrayList<>(),fields=new ArrayList<>();
        for(Map.Entry<String,CompilationUnit> item:units.entrySet())item.getValue().accept(new ASTVisitor(){
            void add(ASTNode n,IMethodBinding binding,Expression receiver,List<?> arguments,String boundary) {
                SourceRef s=f.registry.referenceOf(n);Map<String,Object> row=ExperienceInventory.binding(binding);
                row.put("file",s.fileId);row.put("callSiteId",s.nodeId);row.put("start",s.start);row.put("length",s.length);row.put("astKind",n.getClass().getSimpleName());
                ASTNode p=n.getParent();while(p!=null && !(p instanceof MethodDeclaration) && !(p instanceof Initializer))p=p.getParent();
                row.put("enclosingDeclaration",p instanceof MethodDeclaration?ExperienceInventory.binding(((MethodDeclaration)p).resolveBinding()):p instanceof Initializer?ExperienceInventory.obj("kind","INITIALIZER","start",p.getStartPosition(),"static",Modifier.isStatic(((Initializer)p).getModifiers())):ExperienceInventory.obj("kind","FIELD_OR_TOP_LEVEL_INITIALIZATION"));
                row.put("receiverExpression",reference(receiver,f.registry));List<Object> args=new ArrayList<>();
                for(int i=0;i<arguments.size();i++)args.add(ExperienceInventory.obj("ordinal",i,"reference",reference((Expression)arguments.get(i),f.registry)));
                row.put("arguments",args);row.put("boundaryKind",boundary);row.put("evaluationOrder","Receiver/qualifier first, arguments by ordinal left-to-right; nested calls finish within those expressions; branches exclusive and loops dynamic");
                try{TypedInvoke call=f.registry.invocationForLowering(s.nodeId);row.put("engineInvocationKind",call.kind.toString());row.put("engineReceiver",value(call.receiver));
                    List<Object> values=new ArrayList<>();for(ValueRef v:call.arguments)values.add(value(v));row.put("engineArguments",values);
                    row.put("model",new LibraryRegistry().resolve(call).toString());
                }catch(Exception e){row.put("model","UNSUPPORTED");row.put("diagnostic",e.toString());}
                row.put("runtimeReturnNullExceptionAliasProof","SCOPED_LIBRARY_GATE_ONLY_IF_MODELLED;UNVERIFIED_FOR_HELPER_EXTERNAL_CONSTRUCTOR_BOUNDARIES");calls.add(row);
            }
            public boolean visit(MethodInvocation n){add(n,n.resolveMethodBinding(),n.getExpression(),n.arguments(),"METHOD");return true;}
            public boolean visit(ClassInstanceCreation n){add(n,n.resolveConstructorBinding(),n.getExpression(),n.arguments(),"CONSTRUCTOR");return true;}
            public boolean visit(SuperMethodInvocation n){add(n,n.resolveMethodBinding(),null,n.arguments(),"SUPER_METHOD");return true;}
            public boolean visit(ConstructorInvocation n){add(n,n.resolveConstructorBinding(),null,n.arguments(),"THIS_CONSTRUCTOR");return true;}
            public boolean visit(SuperConstructorInvocation n){add(n,n.resolveConstructorBinding(),n.getExpression(),n.arguments(),"SUPER_CONSTRUCTOR");return true;}
            public boolean visit(SimpleName n){IBinding b=n.resolveBinding();if(b instanceof IVariableBinding && ((IVariableBinding)b).isField()) {
                IVariableBinding v=(IVariableBinding)b;SourceRef s=f.registry.referenceOf(n);ASTNode p=n.getParent();Expression receiver=null;
                if(p instanceof QualifiedName && ((QualifiedName)p).getName()==n)receiver=((QualifiedName)p).getQualifier();
                if(p instanceof FieldAccess && ((FieldAccess)p).getName()==n)receiver=((FieldAccess)p).getExpression();
                Map<String,Object> row=ExperienceInventory.field(v);row.put("file",s.fileId);row.put("useId",s.nodeId);row.put("start",s.start);
                row.put("ownerBindingId",v.getDeclaringClass()==null?null:v.getDeclaringClass().getKey());row.put("receiverOrQualifier",reference(receiver,f.registry));
                row.put("statePolicy",v.getDeclaringClass()==null&&v.getName().equals("length")?"TYPED_ARRAY_LENGTH":Modifier.isStatic(v.getModifiers())&&v.getConstantValue()!=null&&v.getType().isPrimitive()?"RESOLVED_PRIMITIVE_CONSTANT_ONLY":"NO_FINALTOOL_GENERAL_FIELD_STATE_PIPELINE");fields.add(row);
            }return true;}
        });
        Files.writeString(out.resolve("identities.json"),ExperienceInventory.json(ExperienceInventory.obj("revision","experience-receiver-binding-v2","snapshotId",f.index.snapshotId,
            "calls",calls,"fieldUsesIncludingInitialization",fields,"policy","SOURCE_BINDING_AND_EXPRESSION_IDENTITY_ONLY;NO_UNSUPPORTED_RUNTIME_OR_MOCK_PROOF")),StandardOpenOption.CREATE_NEW);
    }
}
