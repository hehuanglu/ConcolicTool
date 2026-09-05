package jcat.frontend;

import java.util.*;
import jcat.domain.Semantics.SourceRef;
import org.eclipse.jdt.core.dom.*;

/** The only owner of AST handles. Adapter copies reuse recorded provenance. */
public final class SourceRegistry {
    private final Map<String, ASTNode> originals = new HashMap<>();
    private final IdentityHashMap<ASTNode, SourceRef> refs = new IdentityHashMap<>();
    ASTNode originalForLowering(String id) {
        ASTNode node = originals.get(id);
        if (node == null) throw new IllegalArgumentException("UNKNOWN_NODE");
        return node;
    }
    void register(ASTNode node, SourceRef ref) {
        if (originals.putIfAbsent(ref.nodeId, node) != null) throw new IllegalArgumentException("Duplicate node identity");
        refs.put(node, ref);
    }
    public SourceRef referenceOf(ASTNode node) {
        SourceRef ref = refs.get(node);
        if (ref == null) throw new IllegalArgumentException("UNREGISTERED_NODE");
        return ref;
    }
    public ASTNode copyForAdapter(String nodeId) {
        ASTNode original = originals.get(nodeId);
        if (original == null) throw new IllegalArgumentException("UNKNOWN_NODE");
        ASTNode copy = ASTNode.copySubtree(AST.newAST(AST.JLS11), original);
        List<ASTNode> before = descendants(original), after = descendants(copy);
        if (before.size() != after.size()) throw new IllegalStateException("COPY_SHAPE_MISMATCH");
        for (int i = 0; i < before.size(); i++) refs.put(after.get(i), referenceOf(before.get(i)));
        return copy;
    }
    private static List<ASTNode> descendants(ASTNode node) {
        List<ASTNode> nodes = new ArrayList<>();
        node.accept(new ASTVisitor() { @Override public void preVisit(ASTNode child) { nodes.add(child); } });
        return nodes;
    }
}
