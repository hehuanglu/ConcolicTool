package jcat.frontend;
import jcat.domain.Semantics.*;
import jcat.domain.Semantics.MethodRef;
import java.nio.file.*;
import java.util.*;
import org.eclipse.jdt.core.dom.*;

/** Exact fixture-only source argument, not an engine inference or Java oracle. */
public final class ExperienceConstantGoalProof {
    public static void main(String[] args)throws Exception {
        Path project=Paths.get(args[0]),source=Paths.get(args[1]),out=Paths.get(args[2]);Files.createDirectory(out);
        JdtFrontend.Result f=new JdtFrontend().parse(new ProjectEnvironment(project,List.of(source),List.of()),out.resolve("snapshot"));
        for(Diagnostic d:f.index.diagnostics)if(d.code.equals("JAVA_COMPILE_ERROR"))throw new AssertionError(d.message);
        MethodRef ref=f.index.methods.values().stream().filter(m->m.signature().equals("ExperienceSmall#constantKinds()J")).findFirst().orElseThrow();
        MethodDeclaration method=(MethodDeclaration)f.registry.originalForLowering(f.index.methodSources.get(ref.bindingId).nodeId);
        if(method.getBody().statements().size()!=1 || !(method.getBody().statements().get(0) instanceof ReturnStatement))throw new AssertionError("EXACT_BODY_REQUIRED");
        Expression result=((ReturnStatement)method.getBody().statements().get(0)).getExpression();
        if(!(result instanceof ConditionalExpression))throw new AssertionError("EXACT_CONDITIONAL_REQUIRED");
        Expression condition=((ConditionalExpression)result).getExpression();
        if(!(condition instanceof QualifiedName))throw new AssertionError("EXACT_TYPE_QUALIFIED_CONSTANT_REQUIRED");
        IBinding resolved=((QualifiedName)condition).resolveBinding();
        if(!(resolved instanceof IVariableBinding) || resolved.isRecovered())throw new AssertionError("RESOLVED_FIELD_REQUIRED");
        IVariableBinding field=(IVariableBinding)resolved;
        if(!field.isField() || !Modifier.isStatic(field.getModifiers()) || !Modifier.isFinal(field.getModifiers()) ||
            !field.getType().isPrimitive() || !field.getType().getName().equals("boolean") || !Boolean.TRUE.equals(field.getConstantValue()) ||
            !field.getName().equals("FLAG") || !field.getDeclaringClass().getQualifiedName().equals("ConstantValues") ||
            !(((QualifiedName)condition).getQualifier().resolveBinding() instanceof ITypeBinding))throw new AssertionError("EXACT_TRUE_CONSTANT_BINDING_REQUIRED");
        SourceRef expression=f.registry.referenceOf(result);
        Map<String,Object> proof=ExperienceInventory.obj("selector",ref.signature(),"methodBindingId",ref.bindingId,
            "expressionNodeId",expression.nodeId,"file",expression.fileId,"start",expression.start,"length",expression.length,
            "constantBindingId",field.getVariableDeclaration().getKey(),"constantOwner",field.getDeclaringClass().getQualifiedName(),
            "constantName",field.getName(),"constantType",field.getType().getName(),"constantValue",field.getConstantValue(),
            "staticFinal",true,"resolved",true,"qualification","TYPE","authority","JLS11_4.12.4_15.25_15.28_12.4.1",
            "disposition","REVIEWED_EXACT_SOURCE_CONSTANT_TRUE_ARGUMENT;RAW_GOALS_RETAINED;NOT_ENGINE_INFEASIBILITY_PROOF");
        Files.writeString(out.resolve("proof.json"),ExperienceInventory.json(proof),StandardOpenOption.CREATE_NEW);
    }
}
