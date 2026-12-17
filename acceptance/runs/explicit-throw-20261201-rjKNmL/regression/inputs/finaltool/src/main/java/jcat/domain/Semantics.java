package jcat.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable, compiler/solver-neutral contracts. No runtime heap identity inferred here. */
public final class Semantics {
    private Semantics() {}

    public static final class SourceRef {
        public final String snapshotId, fileId, nodeId, originNodeId, role;
        public final int start, length;
        public SourceRef(String snapshotId, String fileId, String nodeId, int start, int length,
                         String originNodeId, String role) {
            this.snapshotId = Objects.requireNonNull(snapshotId);
            this.fileId = Objects.requireNonNull(fileId);
            this.nodeId = Objects.requireNonNull(nodeId);
            this.originNodeId = Objects.requireNonNull(originNodeId);
            this.role = Objects.requireNonNull(role);
            if (start < 0 || length < 0) throw new IllegalArgumentException("Invalid source span");
            this.start = start; this.length = length;
        }
        public SourceRef derived(String loweringRole, int ordinal) {
            if (loweringRole.isBlank() || ordinal < 0) throw new IllegalArgumentException("Invalid lowering identity");
            return new SourceRef(snapshotId, fileId, nodeId + "/" + loweringRole + "/" + ordinal,
                    start, length, originNodeId, loweringRole);
        }
    }

    public static final class MethodRef {
        public final String bindingId, owner, name, descriptor, returnType;
        public final List<String> parameterTypes, ownerHierarchy;
        public final boolean isStatic;
        public MethodRef(String bindingId, String owner, String name, String descriptor,
                         String returnType, List<String> parameterTypes, List<String> ownerHierarchy, boolean isStatic) {
            this.bindingId = Objects.requireNonNull(bindingId); this.owner = Objects.requireNonNull(owner);
            this.name = Objects.requireNonNull(name); this.descriptor = Objects.requireNonNull(descriptor);
            this.returnType = Objects.requireNonNull(returnType);
            this.parameterTypes = List.copyOf(parameterTypes); this.ownerHierarchy = List.copyOf(ownerHierarchy);
            this.isStatic = isStatic;
        }
        public String signature() { return owner + "#" + name + descriptor; }
    }

    public static final class ValueRef {
        public final String expressionId, bindingId, type;
        public ValueRef(String expressionId, String bindingId, String type) {
            this.expressionId = Objects.requireNonNull(expressionId);
            this.bindingId = Objects.requireNonNull(bindingId); // empty for non-variable expressions
            this.type = Objects.requireNonNull(type);
        }
    }

    public enum InvocationKind { STATIC, VIRTUAL, INTERFACE }

    public static final class TypedInvoke {
        public final SourceRef source;
        public final MethodRef method;
        public final InvocationKind kind;
        public final ValueRef receiver; // null only for static invocation
        public final List<ValueRef> arguments;
        public TypedInvoke(SourceRef source, MethodRef method, InvocationKind kind,
                           ValueRef receiver, List<ValueRef> arguments) {
            this.source = Objects.requireNonNull(source); this.method = Objects.requireNonNull(method);
            this.kind = Objects.requireNonNull(kind); this.receiver = receiver;
            this.arguments = List.copyOf(arguments);
            if ((kind == InvocationKind.STATIC) != (receiver == null))
                throw new IllegalArgumentException("Receiver/invocation kind mismatch");
        }
    }

    public static final class Diagnostic {
        public final String code, message;
        public final SourceRef source;
        public Diagnostic(String code, String message, SourceRef source) {
            this.code = Objects.requireNonNull(code); this.message = Objects.requireNonNull(message); this.source = source;
        }
    }

    public static final class Index {
        public final String snapshotId;
        public final Map<String, SourceRef> sources;
        public final Map<String, MethodRef> methods;
        public final Map<String, SourceRef> methodSources;
        public final Map<String, ValueRef> variables;
        public final List<TypedInvoke> invocations;
        public final List<Diagnostic> diagnostics;
        public Index(String snapshotId, Map<String, SourceRef> sources, Map<String, MethodRef> methods, Map<String, SourceRef> methodSources,
                     Map<String, ValueRef> variables, List<TypedInvoke> invocations, List<Diagnostic> diagnostics) {
            this.snapshotId = snapshotId; this.sources = Map.copyOf(sources); this.methods = Map.copyOf(methods);
            this.methodSources = Map.copyOf(methodSources);
            this.variables = Map.copyOf(variables); this.invocations = List.copyOf(invocations);
            this.diagnostics = List.copyOf(diagnostics);
        }
        public boolean usable() { return diagnostics.isEmpty(); }
    }
}
