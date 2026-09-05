package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.Semantics.SourceRef;

/** Immutable statement CFG. Expressions retain their typed evaluation trees.
 * MCDC decomposes short-circuit if decisions; it does not certify MC/DC pairs. */
public final class ControlFlowGraph {
    public enum Coverage { BRANCH, MCDC }
    public enum Kind { ENTRY, EXIT, EVAL, RETURN, DECISION, SWITCH, CASE, JUMP }
    public enum EdgeKind { NORMAL, TRUE, FALSE, CASE, DEFAULT, NO_MATCH, BREAK, RETURN }
    public static final class Edge {
        public final String id,target;
        public final EdgeKind kind;
        public final Long caseValue; // absent for all but CASE dispatch
        public final SourceRef conditionSource;
        public Edge(String id,String target,EdgeKind kind,Long value,SourceRef source) {
            this.id=id;this.target=target;this.kind=kind;caseValue=value;conditionSource=source;
        }
        public boolean coverageGoal() {return kind==EdgeKind.TRUE || kind==EdgeKind.FALSE || kind==EdgeKind.CASE || kind==EdgeKind.DEFAULT;}
    }
    public static final class Node {
        public final String id;
        public final Kind kind;
        public final SourceRef source,decisionSource;
        public final Expr expression;
        public final List<Edge> edges;
        Node(String id,Kind kind,SourceRef source,SourceRef decision,Expr expr,List<Edge> edges) {
            this.id=id;this.kind=kind;this.source=source;decisionSource=decision;expression=expr;this.edges=List.copyOf(edges);
        }
    }
    public final Coverage coverage;
    public final String entry,exit;
    public final Map<String,Node> nodes;
    private ControlFlowGraph(Coverage coverage,String entry,String exit,Map<String,Node> nodes) {
        this.coverage=coverage;this.entry=entry;this.exit=exit;
        this.nodes=Collections.unmodifiableMap(new TreeMap<>(nodes));
        Set<String> ids=new HashSet<>();
        for(Node node:nodes.values())for(Edge edge:node.edges) {
            if(!nodes.containsKey(edge.target) || !ids.add(edge.id))throw new IllegalArgumentException("INVALID_CFG_EDGE: "+edge.id);
        }
    }
    public static ControlFlowGraph build(Method method,Coverage coverage) {return new Builder(coverage).build(method);}
    public List<String> canonical() {
        List<String> lines=new ArrayList<>(List.of("coverage="+coverage,"scope=statement-cfg;expressions-are-trees;mcdc-pairs-not-certified","entry="+entry,"exit="+exit));
        for(Node n:nodes.values()) {
            lines.add("NODE\t"+n.id+"\t"+n.kind+"\t"+n.source.fileId+"\t"+n.source.start+"\t"+n.source.length+"\t"+n.source.originNodeId+"\t"+n.source.role);
            for(Edge e:n.edges)lines.add("EDGE\t"+e.id+"\t"+n.id+"\t"+e.target+"\t"+e.kind+"\t"+e.caseValue+"\tgoal="+e.coverageGoal());
        }
        return List.copyOf(lines);
    }
    private static final class Builder {
        final Coverage coverage;final Map<String,Node> nodes=new TreeMap<>();String exit;
        Builder(Coverage coverage) {this.coverage=Objects.requireNonNull(coverage);}
        String id(SourceRef source,String role) {return source.nodeId+"/cfg/"+coverage+"/"+role;}
        String put(SourceRef source,String role,Kind kind,SourceRef decision,Expr expression,List<Edge> edges) {
            String id=id(source,role);
            if(nodes.putIfAbsent(id,new Node(id,kind,source,decision,expression,edges))!=null)throw new IllegalArgumentException("DUPLICATE_CFG_NODE: "+id);
            return id;
        }
        Edge edge(String from,String to,EdgeKind kind,int ordinal,Long value,SourceRef source) {
            return new Edge(from+"/edge/"+kind+"/"+ordinal,to,kind,value,source);
        }
        ControlFlowGraph build(Method method) {
            SourceRef root=method.body.source;
            exit=put(root.derived("cfg-exit",0),"exit",Kind.EXIT,null,null,List.of());
            String body=statement(method.body,exit,null);
            SourceRef start=root.derived("cfg-entry",0);String entry=id(start,"entry");
            put(start,"entry",Kind.ENTRY,null,null,List.of(edge(entry,body,EdgeKind.NORMAL,0,null,null)));
            return new ControlFlowGraph(coverage,entry,exit,nodes);
        }
        String statement(Stmt stmt,String next,String breakTarget) {
            String from=id(stmt.source,stmt.op);
            switch(stmt.op) {
                case "block":
                    for(int i=stmt.children.size()-1;i>=0;i--)next=statement(stmt.children.get(i),next,breakTarget);
                    return next;
                case "eval": case "return":
                    return put(stmt.source,stmt.op,stmt.op.equals("return")?Kind.RETURN:Kind.EVAL,null,stmt.expression,
                        List.of(edge(from,stmt.op.equals("return")?exit:next,stmt.op.equals("return")?EdgeKind.RETURN:EdgeKind.NORMAL,0,null,null)));
                case "break":
                    if(breakTarget==null)throw new IllegalArgumentException("CFG_BREAK_WITHOUT_TARGET");
                    return put(stmt.source,stmt.op,Kind.JUMP,null,null,List.of(edge(from,breakTarget,EdgeKind.BREAK,0,null,null)));
                case "if": {
                    String yes=statement(stmt.children.get(0),next,breakTarget),no=statement(stmt.children.get(1),next,breakTarget);
                    if(coverage==Coverage.MCDC)return condition(stmt.expression,yes,no);
                    return put(stmt.source,stmt.op,Kind.DECISION,stmt.source,stmt.expression,List.of(
                        edge(from,yes,EdgeKind.TRUE,0,null,null),edge(from,no,EdgeKind.FALSE,1,null,null)));
                }
                case "case":
                    return put(stmt.source,stmt.op,Kind.CASE,null,null,List.of(edge(from,next,EdgeKind.NORMAL,0,null,null)));
                case "switch": {
                    // Bodies preserve lexical fall-through independently of dispatch edges.
                    Map<Stmt,String> labels=new IdentityHashMap<>();String body=next;
                    for(int i=stmt.children.size()-1;i>=0;i--) {
                        Stmt child=stmt.children.get(i);body=statement(child,body,next);
                        if(child.op.equals("case"))labels.put(child,body);
                    }
                    List<Edge> edges=new ArrayList<>();int ordinal=0;boolean hasDefault=false;
                    for(Stmt child:stmt.children)if(child.op.equals("case")) {
                        boolean fallback=child.expression==null;hasDefault|=fallback;
                        edges.add(edge(from,labels.get(child),fallback?EdgeKind.DEFAULT:EdgeKind.CASE,ordinal,
                            fallback?null:child.expression.literal,stmt.source.derived("switch-case",ordinal++)));
                    }
                    if(!hasDefault)edges.add(edge(from,next,EdgeKind.NO_MATCH,ordinal,null,stmt.source.derived("switch-case",ordinal)));
                    return put(stmt.source,stmt.op,Kind.SWITCH,null,stmt.expression,edges);
                }
                default:throw new IllegalArgumentException("UNSUPPORTED_CFG_STATEMENT: "+stmt.op);
            }
        }
        String condition(Expr expr,String yes,String no) {
            if(expr.op.equals("unary!"))return condition(expr.args.get(0),no,yes);
            if(expr.op.equals("&&") || expr.op.equals("||")) {
                String next=condition(expr.args.get(expr.args.size()-1),yes,no);
                for(int i=expr.args.size()-2;i>=0;i--)next=condition(expr.args.get(i),expr.op.equals("&&")?next:yes,expr.op.equals("&&")?no:next);
                return next;
            }
            // Non-short-circuit boolean operators need a separate expression-flow
            // lowering before their operands can count as MC/DC conditions.
            String from=id(expr.source,"condition");
            return put(expr.source,"condition",Kind.DECISION,expr.source.derived("mcdc-condition",0),expr,
                List.of(edge(from,yes,EdgeKind.TRUE,0,null,null),edge(from,no,EdgeKind.FALSE,1,null,null)));
        }
    }
}
