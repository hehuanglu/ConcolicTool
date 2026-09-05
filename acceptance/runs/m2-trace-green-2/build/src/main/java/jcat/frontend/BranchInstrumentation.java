package jcat.frontend;

import jcat.domain.Semantics.SourceRef;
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
        final int start,end,order;final String id;
        Probe(Expression expression,String id,int order) {
            start=expression.getStartPosition();end=start+expression.getLength();this.id=id;this.order=order;
        }
    }
    public Plan prepare(SourceRegistry registry,SourceRef method,Path snapshot,Path sourceRoot,Path output) throws IOException {
        ASTNode original=registry.originalForLowering(method.nodeId);
        if(!(original instanceof MethodDeclaration))throw new IllegalArgumentException("TRACE_METHOD_REQUIRED");
        List<Probe> probes=new ArrayList<>();List<String> exclusions=new ArrayList<>();
        original.accept(new ASTVisitor() {
            private void add(Expression expression,String id) {
                // Preserve compile-time constants (including final-local initializers).
                if(expression.resolveConstantExpressionValue()!=null) {exclusions.add(id);return;}
                probes.add(new Probe(expression,id,probes.size()));
            }
            @Override public boolean visit(IfStatement node) {add(node.getExpression(),registry.referenceOf(node).nodeId);return true;}
            @Override public boolean visit(ConditionalExpression node) {add(node.getExpression(),registry.referenceOf(node).nodeId);return true;}
            @Override public boolean visit(InfixExpression node) {
                if(node.getOperator()!=InfixExpression.Operator.CONDITIONAL_AND && node.getOperator()!=InfixExpression.Operator.CONDITIONAL_OR)return true;
                List<Expression> operands=new ArrayList<>(List.of(node.getLeftOperand(),node.getRightOperand()));
                for(Object operand:node.extendedOperands())operands.add((Expression)operand);
                for(int i=0;i<operands.size()-1;i++)add(operands.get(i),registry.referenceOf(node).derived("short-circuit",i+1).nodeId);
                return true;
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
            +"catch(java.io.IOException failure){throw new java.io.UncheckedIOException(failure);}return value;}}\n",StandardOpenOption.CREATE_NEW);
        Set<String> ids=new LinkedHashSet<>();List<String> mapping=new ArrayList<>();
        mapping.add("scope=if,ternary,short-circuit;constant-controls-excluded;not-full-coverage");
        for(Probe probe:probes) {
            if(!ids.add(probe.id))throw new IllegalStateException("DUPLICATE_TRACE_SITE");
            mapping.add(probe.id+"\t"+method.fileId+"\t"+probe.start+"\t"+(probe.end-probe.start));
        }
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
                .forEach(p->result.append(namespace).append(".Recorder.hit(\"").append(escape(p.id)).append("\",("));
            if(i<source.length())result.append(source.charAt(i));
        }
        return result.toString();
    }
    private static String escape(String value) {return value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r");}
}
