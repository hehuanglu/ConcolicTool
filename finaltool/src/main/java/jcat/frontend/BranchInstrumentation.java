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
        private Plan(Path root,Set<String> ids,int excluded) {
            sourceRoot=root;decisionIds=Set.copyOf(ids);excludedConstants=excluded;
        }
    }
    private static final class Probe {
        final int start,end,order;final String id,function;
        Probe(Expression expression,String id,int order) {
            this(expression,id,order,"hit");
        }
        Probe(Expression expression,String id,int order,String function) {
            start=expression.getStartPosition();end=start+expression.getLength();this.id=id;this.order=order;
            this.function=function;
        }
    }
    public Plan prepare(SourceRegistry registry,SourceRef method,Path snapshot,Path sourceRoot,Path output) throws IOException {
        return prepare(registry,method,snapshot,sourceRoot,output,Coverage.BRANCH);
    }
    public Plan prepare(SourceRegistry registry,SourceRef method,Path snapshot,Path sourceRoot,Path output,Coverage coverage) throws IOException {
        ASTNode original=registry.originalForLowering(method.nodeId);
        if(!(original instanceof MethodDeclaration))throw new IllegalArgumentException("TRACE_METHOD_REQUIRED");
        List<Probe> probes=new ArrayList<>();List<String> exclusions=new ArrayList<>();
        Set<ASTNode> split=Collections.newSetFromMap(new IdentityHashMap<>());
        Set<String> switchIds=new LinkedHashSet<>();StringBuilder switchHelpers=new StringBuilder();
        original.accept(new ASTVisitor() {
            private void add(Expression expression,String id) {
                // Preserve compile-time constants (including final-local initializers).
                if(expression.resolveConstantExpressionValue()!=null) {exclusions.add(id);return;}
                probes.add(new Probe(expression,id,probes.size()));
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
            @Override public boolean visit(ReturnStatement node) {
                if(node.getExpression()!=null && logicalRoot(node.getExpression()))mcdc(node.getExpression());
                return true;
            }
            @Override public boolean visit(Assignment node) {
                if(logicalRoot(node.getRightHandSide()))mcdc(node.getRightHandSide());
                return true;
            }
            @Override public boolean visit(VariableDeclarationFragment node) {
                if(node.getInitializer()!=null && logicalRoot(node.getInitializer()))mcdc(node.getInitializer());
                return true;
            }
            @Override public boolean visit(InfixExpression node) {
                if(node.getOperator()!=InfixExpression.Operator.CONDITIONAL_AND && node.getOperator()!=InfixExpression.Operator.CONDITIONAL_OR)return true;
                // A left-associated logical chain nested in a ternary is
                // represented by one outer short-circuit site in the branch
                // contract; do not emit a duplicate probe for its inner AST
                // wrapper. Its operands remain visited and independently
                // instrumented when they are actual control sites.
                if(node.getParent() instanceof InfixExpression && hasConditionalAncestor(node)) return true;
                if(coverage==Coverage.MCDC && hasConditionalAncestor(node)) return true;
                if(coverage==Coverage.BRANCH && node.getParent() instanceof ConditionalExpression && hasLogicalChild(node)) return true;
                if(split.contains(node))return true;
                List<Expression> operands=new ArrayList<>(List.of(node.getLeftOperand(),node.getRightOperand()));
                for(Object operand:node.extendedOperands())operands.add((Expression)operand);
                for(int i=0;i<operands.size()-1;i++)add(operands.get(i),registry.referenceOf(node).derived("short-circuit",i+1).nodeId);
                return true;
            }
            private boolean hasConditionalAncestor(ASTNode node) {
                for(ASTNode parent=node.getParent();parent!=null;parent=parent.getParent())
                    if(parent instanceof ConditionalExpression)return true;
                return false;
            }
            private boolean hasLogicalChild(InfixExpression node) {
                for(Object operand:node.extendedOperands())if(operand instanceof InfixExpression
                        && logicalRoot((Expression)operand))return true;
                return logicalRoot(node.getLeftOperand());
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
        Files.writeString(helper,"package "+namespace+"; public final class Recorder {public static boolean hit(String id, boolean value) {"
            +"try {java.nio.file.Files.writeString(java.nio.file.Paths.get(\"branch-trace.txt\"), id+\"=\"+value+\"\\n\", java.nio.file.StandardOpenOption.APPEND);}"
            +"catch(java.io.IOException failure){throw new java.io.UncheckedIOException(failure);}return value;}"+switchHelpers+"}\n",StandardOpenOption.CREATE_NEW);
        Set<String> ids=new LinkedHashSet<>();List<String> mapping=new ArrayList<>();
        mapping.add("scope=if,ternary,short-circuit,switch-selector;coverage="+coverage+";constant-controls-excluded;not-full-coverage");
        for(Probe probe:probes) {
            if(probe.function.equals("hit") && !ids.add(probe.id))throw new IllegalStateException("DUPLICATE_TRACE_SITE");
            mapping.add(probe.id+"\t"+method.fileId+"\t"+probe.start+"\t"+(probe.end-probe.start));
        }
        ids.addAll(switchIds);
        for(String id:switchIds)mapping.add("SWITCH_ALTERNATIVE\t"+id);
        for(String id:exclusions)mapping.add("EXCLUDED_CONSTANT\t"+id);
        Files.write(output.resolve("branch-sites.txt"),mapping,StandardOpenOption.CREATE_NEW);
        return new Plan(output,ids,exclusions.size());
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
            for(Probe ignored:ends.getOrDefault(i,List.of()))result.append("))");
            List<Probe> opening=starts.getOrDefault(i,List.of());
            opening.stream().sorted(Comparator.<Probe>comparingInt(p->p.end).reversed().thenComparingInt(p->p.order))
                .forEach(p->result.append(namespace).append(".Recorder.").append(p.function).append("(\"").append(escape(p.id)).append("\",("));
            if(i<source.length())result.append(source.charAt(i));
        }
        return result.toString();
    }
    private static String escape(String value) {return value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r");}
}
