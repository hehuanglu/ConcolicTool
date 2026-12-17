package jcat.frontend;

import java.util.*;
import jcat.domain.Semantics.SourceRef;
import org.eclipse.jdt.core.dom.*;

/** The only owner of AST handles. Adapter copies reuse recorded provenance. */
public final class SourceRegistry {
    private final Map<String,jcat.domain.Semantics.TypedInvoke> invocations=new HashMap<>();
    void registerInvocation(jcat.domain.Semantics.TypedInvoke call){invocations.put(call.source.nodeId,call);}
    jcat.domain.Semantics.TypedInvoke invocationForLowering(String id) {
        jcat.domain.Semantics.TypedInvoke call=invocations.get(id);
        if(call==null)throw new IllegalArgumentException("MISSING_TYPED_INVOCATION");return call;
    }
    private final Map<String,String> sourceHashes=new HashMap<>();
    void registerSourceHash(String fileId,String hash){sourceHashes.put(fileId,hash);}
    String sourceHash(SourceRef source){return Objects.requireNonNull(sourceHashes.get(source.fileId),"MISSING_SOURCE_HASH");}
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
    /** Join every lowered identity to an actual original node, not a synthetic
     * intermediate. Reject invented spans/snapshots before publishing mapping. */
    public List<String> provenance(Collection<SourceRef> sources) {
        Map<String,String> lines=new TreeMap<>();
        for(SourceRef source:sources) {
            ASTNode origin=originals.get(source.originNodeId);
            if(origin==null)throw new IllegalArgumentException("UNKNOWN_SOURCE_ORIGIN: "+source.nodeId);
            SourceRef original=referenceOf(origin);
            if(!source.snapshotId.equals(original.snapshotId) || !source.fileId.equals(original.fileId)
                    || source.start!=original.start || source.length!=original.length
                    || !(source.nodeId.equals(original.nodeId) || source.nodeId.startsWith(original.nodeId+"/")))
                throw new IllegalArgumentException("INVALID_SOURCE_PROVENANCE: "+source.nodeId);
            String line=source.nodeId+"\t"+source.originNodeId+"\t"+source.role+"\t"+source.snapshotId+"\t"+
                source.fileId+"\t"+source.start+"\t"+source.length;
            String previous=lines.putIfAbsent(source.nodeId,line);
            if(previous!=null && !previous.equals(line))throw new IllegalArgumentException("CONFLICTING_SOURCE_PROVENANCE");
            lines.putIfAbsent(original.nodeId,original.nodeId+"\t"+original.nodeId+"\t"+original.role+"\t"+
                original.snapshotId+"\t"+original.fileId+"\t"+original.start+"\t"+original.length);
        }
        return List.copyOf(lines.values());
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
