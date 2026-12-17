package jcat.frontend;

import jcat.domain.Semantics.SourceRef;
import jcat.domain.ControlFlowGraph.Coverage;
import org.eclipse.jdt.core.dom.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

/** AST-selected probes on a separate source copy, independent of executable IR. */
public final class BranchInstrumentation {
    public static final class Plan {
        public final Path sourceRoot;
        public final Set<String> decisionIds;
        public final int excludedConstants;
        public final Coverage coverage;
        public final Set<String> arithmeticIds;
        public final Set<String> booleanValueIds;
        private Plan(Path root,Set<String> ids,int excluded,Coverage coverage,Set<String> arithmeticIds,Set<String> booleanValueIds) {
            sourceRoot=root;decisionIds=Set.copyOf(ids);excludedConstants=excluded;this.coverage=coverage;
            this.arithmeticIds=Set.copyOf(arithmeticIds);
            this.booleanValueIds=Set.copyOf(booleanValueIds);
        }
    }
    private static final class Probe {
        final int start,end,order;final String id,function;final boolean preserveFlow;
        Probe(Expression expression,String id,int order) {
            this(expression,id,order,"hit");
        }
        Probe(Expression expression,String id,int order,String function) {
            this(expression,id,order,function,function.equals("hit") || function.equals("booleanValue"));
        }
        Probe(Expression expression,String id,int order,String function,boolean preserveFlow) {
            start=expression.getStartPosition();end=start+expression.getLength();this.id=id;this.order=order;
            this.function=function;
            this.preserveFlow=preserveFlow;
        }
    }
    public Plan prepare(SourceRegistry registry,SourceRef method,Path snapshot,Path sourceRoot,Path output) throws IOException {
        return prepare(registry,method,snapshot,sourceRoot,output,Coverage.BRANCH);
    }
    public Plan prepare(SourceRegistry registry,SourceRef method,Path snapshot,Path sourceRoot,Path output,Coverage coverage) throws IOException {
        ASTNode original=registry.originalForLowering(method.nodeId);
        if(!(original instanceof MethodDeclaration))throw new IllegalArgumentException("TRACE_METHOD_REQUIRED");
        List<Probe> probes=new ArrayList<>();Set<String> exclusions=new LinkedHashSet<>(),probeIds=new HashSet<>();
        Set<String> implicitArrayLoops=new LinkedHashSet<>();
        Set<ASTNode> split=Collections.newSetFromMap(new IdentityHashMap<>());
        Set<String> switchIds=new LinkedHashSet<>();StringBuilder switchHelpers=new StringBuilder();
        Set<String> arithmeticIds=new LinkedHashSet<>(),arithmeticConstants=new LinkedHashSet<>();
        Set<String> booleanValueIds=new LinkedHashSet<>();
        original.accept(new ASTVisitor() {
            private void booleanValue(Expression expression) {
                ITypeBinding type=expression.resolveTypeBinding();
                if(type==null || !type.isPrimitive() || !type.getName().equals("boolean")
                        || expression.resolveConstantExpressionValue()!=null)return;
                String id=registry.referenceOf(expression).derived("boolean-value",0).nodeId;
                ASTNode parent=expression.getParent();
                // Java statement expressions must remain assignments or calls.
                // A statement assignment's DA facts hold after either value.
                boolean statementAssignment=expression instanceof Assignment &&
                    (parent instanceof ExpressionStatement || parent instanceof ForStatement &&
                    (((ForStatement)parent).initializers().contains(expression) ||
                     ((ForStatement)parent).updaters().contains(expression)));
                if(booleanValueIds.add(id))probes.add(new Probe(expression,id,probes.size(),"booleanValue",!statementAssignment));
            }
            @Override public boolean visit(SimpleName node) {
                IBinding binding=node.resolveBinding();
                if(!(binding instanceof IVariableBinding) || ((IVariableBinding)binding).isField())return true;
                ASTNode parent=node.getParent();
                if((parent instanceof VariableDeclaration && ((VariableDeclaration)parent).getName()==node)
                        || (parent instanceof Assignment && ((Assignment)parent).getLeftHandSide()==node))return true;
                booleanValue(node);return true;
            }
            private void add(Expression expression,String id) {
                // Preserve compile-time constants (including final-local initializers).
                if(expression.resolveConstantExpressionValue()!=null) {exclusions.add(id);return;}
                if(probeIds.add(id))probes.add(new Probe(expression,id,probes.size()));
            }
            private void divisor(Expression operation,Expression operand,SourceRef site) {
                String id=site.derived("divisor-nonzero",0).nodeId;
                if(operation.resolveConstantExpressionValue()!=null) {arithmeticConstants.add(id);return;}
                if(!arithmeticIds.add(id))throw new IllegalStateException("DUPLICATE_ARITHMETIC_SITE");
                probes.add(new Probe(operand,id,probes.size(),"divisor"));
            }
            @Override public boolean visit(Assignment node) {
                booleanValue(node);
                if(node.getOperator()==Assignment.Operator.DIVIDE_ASSIGN || node.getOperator()==Assignment.Operator.REMAINDER_ASSIGN)
                    divisor(node,node.getRightHandSide(),registry.referenceOf(node));
                return true;
            }
            private void mcdc(Expression expression) {
                if(expression instanceof ParenthesizedExpression) {mcdc(((ParenthesizedExpression)expression).getExpression());return;}
                if(expression instanceof CastExpression && ((CastExpression)expression).getType().isPrimitiveType()
                        && ((PrimitiveType)((CastExpression)expression).getType()).getPrimitiveTypeCode()==PrimitiveType.BOOLEAN) {
                    mcdc(((CastExpression)expression).getExpression());return;
                }
                if(expression instanceof PrefixExpression && ((PrefixExpression)expression).getOperator()==PrefixExpression.Operator.NOT) {
                    mcdc(((PrefixExpression)expression).getOperand());return;
                }
                if(expression instanceof InfixExpression) {
                    InfixExpression infix=(InfixExpression)expression;
                    if(infix.getOperator()==InfixExpression.Operator.CONDITIONAL_AND || infix.getOperator()==InfixExpression.Operator.CONDITIONAL_OR) {
                        split.add(infix);mcdc(infix.getLeftOperand());mcdc(infix.getRightOperand());
                        for(Object operand:infix.extendedOperands())mcdc((Expression)operand);
                        return;
                    }
                }
                add(expression,registry.referenceOf(expression).derived("mcdc-condition",0).nodeId);
            }
            private boolean logicalRoot(Expression expression) {
                if(!(expression instanceof InfixExpression))return false;
                InfixExpression.Operator operator=((InfixExpression)expression).getOperator();
                return operator==InfixExpression.Operator.CONDITIONAL_AND || operator==InfixExpression.Operator.CONDITIONAL_OR;
            }
            @Override public boolean visit(IfStatement node) {
                if(coverage==Coverage.MCDC)mcdc(node.getExpression());else add(node.getExpression(),registry.referenceOf(node).nodeId);
                return true;
            }
            @Override public boolean visit(WhileStatement node) {add(node.getExpression(),registry.referenceOf(node).nodeId);return true;}
            @Override public boolean visit(DoStatement node) {add(node.getExpression(),registry.referenceOf(node).nodeId);return true;}
            @Override public boolean visit(ForStatement node) {
                if(node.getExpression()!=null)add(node.getExpression(),registry.referenceOf(node).nodeId);
                else exclusions.add(registry.referenceOf(node).nodeId); // implicit constant true, JLS 14.14.1
                return true;
            }
            @Override public boolean visit(EnhancedForStatement node) {
                ITypeBinding type=node.getExpression().resolveTypeBinding();
                if(type!=null && type.isArray())implicitArrayLoops.add(registry.referenceOf(node).nodeId);
                return true;
            }
            @Override public boolean visit(SwitchStatement node) {
                List<Long> values=new ArrayList<>();List<SwitchCase> labels=new ArrayList<>();boolean hasDefault=false;
                for(Object item:node.statements())if(item instanceof SwitchCase) {
                    SwitchCase label=(SwitchCase)item;labels.add(label);hasDefault|=label.isDefault();
                    if(!label.isDefault()) {
                        Object value=label.getExpression().resolveConstantExpressionValue();
                        values.add(value instanceof Character?(long)(Character)value:((Number)value).longValue());
                    }
                }
                String function="select"+probes.size(),base=registry.referenceOf(node).nodeId;
                String unmatched=values.isEmpty()?"true":values.stream().map(v->"value!="+v).collect(Collectors.joining(" && "));
                switchHelpers.append("public static int ").append(function).append("(String id,int value){");
                int ordinal=0,valueIndex=0;
                for(SwitchCase label:labels) {
                    String condition=label.isDefault()?unmatched:"value=="+values.get(valueIndex++);
                    switchIds.add(base+"/switch-case/"+ordinal);
                    switchHelpers.append("hit(id+\"/switch-case/").append(ordinal++).append("\",").append(condition).append(");");
                }
                if(!hasDefault) {
                    switchIds.add(base+"/switch-case/"+ordinal);
                    switchHelpers.append("hit(id+\"/switch-case/").append(ordinal).append("\",").append(unmatched).append(");");
                }
                switchHelpers.append("return value;}");
                probes.add(new Probe(node.getExpression(),base,probes.size(),function));return true;
            }
            @Override public boolean visit(ConditionalExpression node) {
                add(node.getExpression(),registry.referenceOf(node).nodeId);
                if(coverage==Coverage.MCDC && logicalRoot(node.getExpression()))mcdc(node.getExpression());
                return true;
            }
            @Override public boolean visit(InfixExpression node) {
                if(node.getOperator()!=InfixExpression.Operator.CONDITIONAL_AND && node.getOperator()!=InfixExpression.Operator.CONDITIONAL_OR)
                    booleanValue(node);
                if(node.getOperator()==InfixExpression.Operator.DIVIDE || node.getOperator()==InfixExpression.Operator.REMAINDER) {
                    List<Expression> operands=new ArrayList<>(List.of(node.getRightOperand()));
                    for(Object operand:node.extendedOperands())operands.add((Expression)operand);
                    for(int i=0;i<operands.size();i++)divisor(node,operands.get(i),registry.referenceOf(node).derived("operator",i+1));
                }
                if(node.getOperator()!=InfixExpression.Operator.CONDITIONAL_AND && node.getOperator()!=InfixExpression.Operator.CONDITIONAL_OR)return true;
                if(split.contains(node))return true;
                if(coverage==Coverage.MCDC) {mcdc(node);return true;}
                List<Expression> operands=new ArrayList<>(List.of(node.getLeftOperand(),node.getRightOperand()));
                for(Object operand:node.extendedOperands())operands.add((Expression)operand);
                for(int i=0;i<operands.size()-1;i++)add(operands.get(i),registry.referenceOf(node).derived("short-circuit",i+1).nodeId);
                tail(operands.get(operands.size()-1));
                return true;
            }
            private void tail(Expression expression) {
                if(expression instanceof ParenthesizedExpression) {tail(((ParenthesizedExpression)expression).getExpression());return;}
                if(expression instanceof PrefixExpression && ((PrefixExpression)expression).getOperator()==PrefixExpression.Operator.NOT) {
                    tail(((PrefixExpression)expression).getOperand());return;
                }
                if(expression instanceof CastExpression && ((CastExpression)expression).getType().isPrimitiveType()
                        && ((PrimitiveType)((CastExpression)expression).getType()).getPrimitiveTypeCode()==PrimitiveType.BOOLEAN) {
                    tail(((CastExpression)expression).getExpression());return;
                }
                // A logical tail is visited separately; only its final atom
                // completes the enclosing logical value.
                if(logicalRoot(expression))return;
                add(expression,registry.referenceOf(expression).derived("mcdc-condition",0).nodeId);
            }
        });
        String namespace="__jcat_trace_"+method.snapshotId.substring(0,16);
        Path target=snapshot.resolve(method.fileId).normalize();
        if(!target.startsWith(sourceRoot.normalize()))throw new IOException("TRACE_SOURCE_OUTSIDE_ROOT");
        String text=Files.readString(target);
        Files.createDirectory(output);
        try(java.util.stream.Stream<Path> walk=Files.walk(sourceRoot)) {
            for(Path file:walk.sorted().collect(Collectors.toList())) {
                if(Files.isSymbolicLink(file))throw new IOException("TRACE_SYMLINK_SOURCE");
                if(!Files.isRegularFile(file) || !file.toString().endsWith(".java"))continue;
                // Conservative collision rejection; never rewrite user identifiers.
                if(Files.readString(file).contains(namespace))throw new IOException("TRACE_NAMESPACE_COLLISION");
                Path dest=output.resolve(sourceRoot.relativize(file));Files.createDirectories(dest.getParent());
                if(file.equals(target))Files.writeString(dest,rewrite(text,probes,namespace),StandardOpenOption.CREATE_NEW);
                else Files.copy(file,dest);
            }
        }
        Path helper=output.resolve(namespace).resolve("Recorder.java");Files.createDirectories(helper.getParent());
        Files.writeString(helper,"package "+namespace+"; public final class Recorder {"
            +"private static void write(String file,String text){try {java.nio.file.Files.writeString(java.nio.file.Paths.get(file),text+\"\\n\",java.nio.file.StandardOpenOption.APPEND);}catch(java.io.IOException failure){throw new java.io.UncheckedIOException(failure);}}"
            +"private static void event(String kind,String id,boolean value){write(\"evaluation-trace.txt\",kind+\"\\t\"+id+\"=\"+value);}"
            +"public static boolean hit(String id,boolean value){event(\"CONTROL\",id,value);write(\"branch-trace.txt\",id+\"=\"+value);return value;}"
            +"public static boolean booleanValue(String id,boolean value){event(\"BOOLEAN_VALUE\",id,value);write(\"boolean-value-trace.txt\",id+\"=\"+value);return value;}"
            +"private static void arithmetic(String id,boolean value){event(\"ARITHMETIC\",id,value);write(\"arithmetic-trace.txt\",id+\"=\"+value);}"
            +"public static int divisor(String id,int value){arithmetic(id,value!=0);return value;}"
            +"public static long divisor(String id,long value){arithmetic(id,value!=0);return value;}"+switchHelpers+"}\n",StandardOpenOption.CREATE_NEW);
        Set<String> ids=new LinkedHashSet<>();List<String> mapping=new ArrayList<>();
        mapping.add("scope=if,ternary,short-circuit,switch-selector,while,do,for,boolean-atoms,assignments,divisors;coverage="+coverage+";constant-controls-excluded;not-full-coverage");
        for(Probe probe:probes) {
            if(probe.function.equals("hit") && !ids.add(probe.id))throw new IllegalStateException("DUPLICATE_TRACE_SITE");
            mapping.add(probe.id+"\t"+method.fileId+"\t"+probe.start+"\t"+(probe.end-probe.start));
        }
        ids.addAll(switchIds);
        for(String id:switchIds)mapping.add("SWITCH_ALTERNATIVE\t"+id);
        for(String id:exclusions)mapping.add("EXCLUDED_CONSTANT\t"+id);
        for(String id:implicitArrayLoops)mapping.add("EXCLUDED_IMPLICIT_ARRAY_LOOP\t"+id);
        for(String id:arithmeticConstants)mapping.add("EXCLUDED_ARITHMETIC_CONSTANT\t"+id);
        Files.write(output.resolve("branch-sites.txt"),mapping,StandardOpenOption.CREATE_NEW);
        return new Plan(output,ids,exclusions.size(),coverage,arithmeticIds,booleanValueIds);
    }
    private String rewrite(String source,List<Probe> probes,String namespace) {
        Map<Integer,List<Probe>> starts=new TreeMap<>(),ends=new TreeMap<>();
        for(Probe probe:probes) {
            if(probe.start<0 || probe.end>source.length() || probe.start>=probe.end)throw new IllegalArgumentException("TRACE_INVALID_SPAN");
            starts.computeIfAbsent(probe.start,k->new ArrayList<>()).add(probe);
            ends.computeIfAbsent(probe.end,k->new ArrayList<>()).add(probe);
        }
        StringBuilder result=new StringBuilder();
        for(int i=0;i<=source.length();i++) {
            ends.getOrDefault(i,List.of()).stream()
                .sorted(Comparator.<Probe>comparingInt(p->p.start).reversed().thenComparing(Comparator.comparingInt((Probe p)->p.order).reversed()))
                .forEach(p->{
                    if(p.preserveFlow) {
                        String call=namespace+".Recorder."+p.function+"(\""+escape(p.id)+"\",";
                        // Keep both true/false definite-assignment facts.
                        // C is evaluated once; each outcome invokes one probe.
                        result.append(") && (").append(call).append("true) || true)) || (")
                            .append(call).append("false) && false))");
                    } else result.append("))");
                });
            List<Probe> opening=starts.getOrDefault(i,List.of());
            opening.stream().sorted(Comparator.<Probe>comparingInt(p->p.end).reversed().thenComparingInt(p->p.order))
                .forEach(p->{
                    if(p.preserveFlow)result.append("(((");
                    else result.append(namespace).append(".Recorder.").append(p.function).append("(\"").append(escape(p.id)).append("\",(");
                });
            if(i<source.length())result.append(source.charAt(i));
        }
        return result.toString();
    }
    private static String escape(String value) {return value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r");}
}
