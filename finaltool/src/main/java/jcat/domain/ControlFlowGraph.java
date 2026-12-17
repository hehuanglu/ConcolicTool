package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.Semantics.SourceRef;
import jcat.domain.SolverContract.Sort;

/** Immutable statement CFG. Expressions retain their typed evaluation trees.
 * MCDC decomposes short-circuit if decisions; McDcReport evaluates witnesses. */
public final class ControlFlowGraph {
    public enum Coverage { BRANCH, MCDC }
    public enum Kind { ENTRY, EXIT, THROW, THROW_STATEMENT, DECLARE, EVAL, RETURN, DECISION, LOOP, DO_LOOP, SWITCH, CASE, JUMP }
    public enum EdgeKind { NORMAL, TRUE, FALSE, BACK, CASE, DEFAULT, NO_MATCH, BREAK, CONTINUE, RETURN, THROW }
    public static final class Edge {
        public final String id,target;
        public final EdgeKind kind;
        public final Long caseValue; // absent for all but CASE dispatch
        public final SourceRef conditionSource;
        /** Overall decision result when this edge exits one decision group. */
        public final Boolean decisionOutcome;
        public Edge(String id,String target,EdgeKind kind,Long value,SourceRef source,Boolean outcome) {
            this.id=id;this.target=target;this.kind=kind;caseValue=value;conditionSource=source;
            decisionOutcome=outcome;
        }
        public boolean coverageGoal() {return kind==EdgeKind.TRUE || kind==EdgeKind.FALSE || kind==EdgeKind.CASE || kind==EdgeKind.DEFAULT;}
    }
    public static final class DecisionGroup {
        public final String id;
        public final List<String> conditions;
        public final String trueTarget,falseTarget;
        DecisionGroup(String id,List<String> conditions,String yes,String no) {
            this.id=id;this.conditions=List.copyOf(conditions);trueTarget=yes;falseTarget=no;
        }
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
    public final String entry,exit,exceptionalExit;
    public final Map<String,Node> nodes;
    public final Map<String,DecisionGroup> decisionGroups;
    private ControlFlowGraph(Coverage coverage,String entry,String exit,String exceptionalExit,Map<String,Node> nodes,Map<String,DecisionGroup> groups) {
        this.coverage=coverage;this.entry=entry;this.exit=exit;this.exceptionalExit=exceptionalExit;
        this.nodes=Collections.unmodifiableMap(new TreeMap<>(nodes));
        decisionGroups=Collections.unmodifiableMap(new TreeMap<>(groups));
        Set<String> ids=new HashSet<>();
        for(Node node:nodes.values())for(Edge edge:node.edges) {
            if(!nodes.containsKey(edge.target) || !ids.add(edge.id))throw new IllegalArgumentException("INVALID_CFG_EDGE: "+edge.id);
        }
    }
    public static ControlFlowGraph build(Method method,Coverage coverage) {return new Builder(coverage).build(method);}
    /** All emitted identities, including temporary expressions and trace sites. */
    public List<SourceRef> sources() {
        Map<String,SourceRef> refs=new TreeMap<>();
        for(Node node:nodes.values()) {
            refs.put(node.source.nodeId,node.source);
            if(node.decisionSource!=null)refs.put(node.decisionSource.nodeId,node.decisionSource);
            for(Edge edge:node.edges)if(edge.conditionSource!=null)refs.put(edge.conditionSource.nodeId,edge.conditionSource);
            expressionSources(node.expression,refs);
        }
        return List.copyOf(refs.values());
    }
    private static void expressionSources(Expr expression,Map<String,SourceRef> refs) {
        if(expression==null)return;
        refs.put(expression.source.nodeId,expression.source);
        if(expression.sort==Sort.BOOL && !expression.op.equals("literal") && !expression.op.equals("declare")) {
            SourceRef event=expression.source.derived("boolean-value",0);refs.put(event.nodeId,event);
        }
        for(SourceRef source:expression.operatorSources)refs.put(source.nodeId,source);
        if(BoxedRecord.supported(expression.valueType.keyword) || expression.op.equals("convert") || expression.op.startsWith("lib:") || expression.op.equals("array-read") || expression.op.equals("array-length") || expression.op.equals("unbox") || expression.op.equals("/") || expression.op.equals("%"))
            for(SourceRef source:expression.operatorSources) {
                SourceRef event=source.derived("divisor-nonzero",0);refs.put(event.nodeId,event);
            }
        if(expression.op.equals("/=") || expression.op.equals("%=") || expression.op.endsWith(":/=") || expression.op.endsWith(":%=")) {
            SourceRef event=expression.source.derived("divisor-nonzero",0);refs.put(event.nodeId,event);
        }
        for(Expr child:expression.args)expressionSources(child,refs);
    }
    public List<String> canonical() {
        List<String> lines=new ArrayList<>(List.of("coverage="+coverage,"scope=recursive-primitive-control;while-do-for;labeled-break-continue;loop-bound=3;mcdc-policy=MASKING_SHORT_CIRCUIT_OBSERVED_WITNESSES","entry="+entry,"exit="+exit,"exceptionalExit="+exceptionalExit));
        for(Node n:nodes.values()) {
            lines.add("NODE\t"+n.id+"\t"+n.kind+"\t"+n.source.fileId+"\t"+n.source.start+"\t"+n.source.length+"\t"+n.source.originNodeId+"\t"+n.source.role);
            if(n.decisionSource!=null)lines.add("DECISION_SITE\t"+n.id+"\t"+n.decisionSource.nodeId);
            for(Edge e:n.edges)lines.add("EDGE\t"+e.id+"\t"+n.id+"\t"+e.target+"\t"+e.kind+"\t"+e.caseValue+"\tgoal="+e.coverageGoal()+"\tdecisionOutcome="+e.decisionOutcome);
        }
        for(DecisionGroup g:decisionGroups.values())lines.add("DECISION_GROUP\t"+g.id+"\t"+g.trueTarget+"\t"+g.falseTarget+"\t"+String.join(",",g.conditions));
        return List.copyOf(lines);
    }
    private static final class Builder {
        final Coverage coverage;final Map<String,Node> nodes=new TreeMap<>();final Map<String,DecisionGroup> groups=new TreeMap<>();String exit,exceptionalExit;
        int expressionLeafOrdinal;
        int expressionTempOrdinal;
        Builder(Coverage coverage) {this.coverage=Objects.requireNonNull(coverage);}
        String id(SourceRef source,String role) {return source.nodeId+"/cfg/"+coverage+"/"+role;}
        String put(SourceRef source,String role,Kind kind,SourceRef decision,Expr expression,List<Edge> edges) {
            String id=id(source,role);
            if(nodes.putIfAbsent(id,new Node(id,kind,source,decision,expression,edges))!=null)throw new IllegalArgumentException("DUPLICATE_CFG_NODE: "+id);
            return id;
        }
        Edge edge(String from,String to,EdgeKind kind,int ordinal,Long value,SourceRef source) {
            return edge(from,to,kind,ordinal,value,source,null);
        }
        Edge edge(String from,String to,EdgeKind kind,int ordinal,Long value,SourceRef source,Boolean outcome) {
            return new Edge(from+"/edge/"+kind+"/"+ordinal,to,kind,value,source,outcome);
        }
        ControlFlowGraph build(Method method) {
            SourceRef root=method.body.source;
            exit=put(root.derived("cfg-exit",0),"exit",Kind.EXIT,null,null,List.of());
            exceptionalExit=put(root.derived("cfg-throw",0),"throw",Kind.THROW,null,null,List.of());
            String body=statement(method.body,exit,null,null,Map.of(),Map.of());
            SourceRef start=root.derived("cfg-entry",0);String entry=id(start,"entry");
            put(start,"entry",Kind.ENTRY,null,null,List.of(edge(entry,body,EdgeKind.NORMAL,0,null,null)));
            return new ControlFlowGraph(coverage,entry,exit,exceptionalExit,nodes,groups);
        }
        String statement(Stmt stmt,String next,String breakTarget,String continueTarget,
                         Map<String,String> labeledBreaks,Map<String,String> labeledContinues) {
            if(!stmt.label.isEmpty()) {
                labeledBreaks=new HashMap<>(labeledBreaks);
                labeledBreaks.put(stmt.label,next);
            }
            String from=id(stmt.source,stmt.op);
            switch(stmt.op) {
                case "label": {
                    Stmt body=stmt.children.get(0);
                    // Only the directly labeled iteration statement is a
                    // continue target; outer: inner: loop is not two aliases.
                    if(Set.of("while","do","for").contains(body.op))
                        body=new Stmt(body.op,body.expression,body.children,body.source,stmt.label,body.targetLabel);
                    String entry=statement(body,next,breakTarget,continueTarget,labeledBreaks,labeledContinues);
                    return put(stmt.source,stmt.op,Kind.JUMP,null,null,
                        List.of(edge(from,entry,EdgeKind.NORMAL,0,null,null)));
                }
                case "block":
                    for(int i=stmt.children.size()-1;i>=0;i--)next=statement(stmt.children.get(i),next,breakTarget,continueTarget,labeledBreaks,labeledContinues);
                    return next;
                case "throw":
                    if(controlledExpression(stmt.expression))return expressionStatement(stmt,next);
                    return throwStatement(from,stmt.source,stmt.expression);
                case "eval": case "return":
                    if(controlledExpression(stmt.expression))return expressionStatement(stmt,next);
                    return put(stmt.source,stmt.op,stmt.op.equals("return")?Kind.RETURN:Kind.EVAL,null,stmt.expression,
                        expressionEdges(from,stmt.expression,stmt.op.equals("return")?exit:next,
                            stmt.op.equals("return")?EdgeKind.RETURN:EdgeKind.NORMAL));
                case "break":
                    if(!stmt.targetLabel.isEmpty())breakTarget=labeledBreaks.get(stmt.targetLabel);
                    if(breakTarget==null)throw new IllegalArgumentException("CFG_BREAK_WITHOUT_TARGET");
                    return put(stmt.source,stmt.op,Kind.JUMP,null,null,List.of(edge(from,breakTarget,EdgeKind.BREAK,0,null,null)));
                case "continue":
                    if(!stmt.targetLabel.isEmpty())continueTarget=labeledContinues.get(stmt.targetLabel);
                    if(continueTarget==null)throw new IllegalArgumentException("CFG_CONTINUE_WITHOUT_TARGET");
                    return put(stmt.source,stmt.op,Kind.JUMP,null,null,List.of(edge(from,continueTarget,EdgeKind.CONTINUE,0,null,null)));
                case "if": {
                    String yes=statement(stmt.children.get(0),next,breakTarget,continueTarget,labeledBreaks,labeledContinues),
                        no=statement(stmt.children.get(1),next,breakTarget,continueTarget,labeledBreaks,labeledContinues);
                    SourceRef trueSource=stmt.source.derived("decision-outcome-true",0);
                    SourceRef falseSource=stmt.source.derived("decision-outcome-false",0);
                    String trueOutcome=id(trueSource,"outcome-true"),falseOutcome=id(falseSource,"outcome-false");
                    put(trueSource,"outcome-true",Kind.JUMP,null,null,List.of(edge(trueOutcome,yes,EdgeKind.NORMAL,0,null,null)));
                    put(falseSource,"outcome-false",Kind.JUMP,null,null,List.of(edge(falseOutcome,no,EdgeKind.NORMAL,0,null,null)));
                    String groupId=stmt.source.nodeId+"/decision";
                    if(coverage==Coverage.MCDC) {
                        List<String> conditions=new ArrayList<>();
                        String start=condition(stmt.expression,trueOutcome,falseOutcome,trueOutcome,falseOutcome,conditions);
                        conditions.sort(Comparator.comparingInt((String value)->nodes.get(value).source.start).thenComparing(value->value));
                        groups.put(groupId,new DecisionGroup(groupId,conditions,trueOutcome,falseOutcome));return start;
                    }
                    List<Edge> edges=new ArrayList<>(List.of(edge(from,trueOutcome,EdgeKind.TRUE,0,null,null,true),
                        edge(from,falseOutcome,EdgeKind.FALSE,1,null,null,false)));
                    PreparedValue value=prepareValue(stmt.expression,from);
                    addThrow(from,value.expression,edges);
                    String node=put(stmt.source,stmt.op,Kind.DECISION,stmt.source,value.expression,edges);
                    groups.put(groupId,new DecisionGroup(groupId,List.of(node),trueOutcome,falseOutcome));return value.entry;
                }
                case "while": {
                    String conditionId=id(stmt.source,"while");
                    PreparedValue value=prepareValue(stmt.expression,conditionId);
                    if(!stmt.label.isEmpty()) {
                        labeledContinues=new HashMap<>(labeledContinues);
                        labeledContinues.put(stmt.label,value.entry);
                    }
                    SourceRef backSource=stmt.source.derived("while.back",0);String back=id(backSource,"back");
                    put(backSource,"back",Kind.JUMP,null,null,List.of(edge(back,value.entry,EdgeKind.BACK,0,null,null)));
                    String body=statement(stmt.children.get(0),back,next,value.entry,labeledBreaks,labeledContinues);
                    List<Edge> edges=new ArrayList<>(List.of(edge(conditionId,body,EdgeKind.TRUE,0,null,null,true),
                        edge(conditionId,next,EdgeKind.FALSE,1,null,null,false)));
                    addThrow(conditionId,value.expression,edges);
                    String node=put(stmt.source,"while",Kind.LOOP,stmt.source,value.expression,edges);
                    groups.put(stmt.source.nodeId+"/loop-decision",new DecisionGroup(stmt.source.nodeId+"/loop-decision",List.of(node),body,next));
                    return value.entry;
                }
                case "do": {
                    String conditionId=id(stmt.source,"do");
                    PreparedValue value=prepareValue(stmt.expression,conditionId);
                    if(!stmt.label.isEmpty()) {
                        labeledContinues=new HashMap<>(labeledContinues);
                        labeledContinues.put(stmt.label,value.entry);
                    }
                    String body=statement(stmt.children.get(0),value.entry,next,value.entry,labeledBreaks,labeledContinues);
                    SourceRef backSource=stmt.source.derived("do.back",0);String back=id(backSource,"back");
                    put(backSource,"back",Kind.JUMP,null,null,List.of(edge(back,body,EdgeKind.BACK,0,null,null)));
                    List<Edge> edges=new ArrayList<>(List.of(edge(conditionId,back,EdgeKind.TRUE,0,null,null,true),
                        edge(conditionId,next,EdgeKind.FALSE,1,null,null,false)));
                    addThrow(conditionId,value.expression,edges);
                    String node=put(stmt.source,"do",Kind.DO_LOOP,stmt.source,value.expression,edges);
                    groups.put(stmt.source.nodeId+"/loop-decision",new DecisionGroup(stmt.source.nodeId+"/loop-decision",List.of(node),body,next));
                    return body;
                }
                case "for": {
                    String conditionId=id(stmt.source,"for");
                    PreparedValue value=prepareValue(stmt.expression,conditionId);
                    SourceRef backSource=stmt.source.derived("for.back",0);String back=id(backSource,"back");
                    put(backSource,"back",Kind.JUMP,null,null,List.of(edge(back,value.entry,EdgeKind.BACK,0,null,null)));
                    String update=statement(stmt.children.get(2),back,next,value.entry,labeledBreaks,labeledContinues);
                    if(!stmt.label.isEmpty()) {
                        labeledContinues=new HashMap<>(labeledContinues);
                        labeledContinues.put(stmt.label,update);
                    }
                    String body=statement(stmt.children.get(1),update,next,update,labeledBreaks,labeledContinues);
                    List<Edge> edges=new ArrayList<>(List.of(edge(conditionId,body,EdgeKind.TRUE,0,null,null,true),
                        edge(conditionId,next,EdgeKind.FALSE,1,null,null,false)));
                    addThrow(conditionId,value.expression,edges);
                    String node=put(stmt.source,"for",Kind.LOOP,stmt.source,value.expression,edges);
                    groups.put(stmt.source.nodeId+"/loop-decision",new DecisionGroup(stmt.source.nodeId+"/loop-decision",List.of(node),body,next));
                    return statement(stmt.children.get(0),value.entry,next,value.entry,labeledBreaks,labeledContinues);
                }
                case "declare":
                    return put(stmt.source,stmt.op,Kind.DECLARE,null,stmt.expression,
                        List.of(edge(from,next,EdgeKind.NORMAL,0,null,null)));
                case "case":
                    return put(stmt.source,stmt.op,Kind.CASE,null,null,List.of(edge(from,next,EdgeKind.NORMAL,0,null,null)));
                case "switch": {
                    // Bodies preserve lexical fall-through independently of dispatch edges.
                    Map<Stmt,String> labels=new IdentityHashMap<>();String body=next;
                    for(int i=stmt.children.size()-1;i>=0;i--) {
                        Stmt child=stmt.children.get(i);body=statement(child,body,next,continueTarget,labeledBreaks,labeledContinues);
                        if(child.op.equals("case"))labels.put(child,body);
                    }
                    List<Edge> edges=new ArrayList<>();int ordinal=0;boolean hasDefault=false;
                    for(Stmt child:stmt.children)if(child.op.equals("case")) {
                        boolean fallback=child.expression==null;hasDefault|=fallback;
                        edges.add(edge(from,labels.get(child),fallback?EdgeKind.DEFAULT:EdgeKind.CASE,ordinal,
                            fallback?null:child.expression.literal,stmt.source.derived("switch-case",ordinal++)));
                    }
                    if(!hasDefault)edges.add(edge(from,next,EdgeKind.NO_MATCH,ordinal,null,stmt.source.derived("switch-case",ordinal)));
                    PreparedValue value=prepareValue(stmt.expression,from);
                    addThrow(from,value.expression,edges);
                    put(stmt.source,stmt.op,Kind.SWITCH,null,value.expression,edges);
                    return value.entry;
                }
                default:throw new IllegalArgumentException("UNSUPPORTED_CFG_STATEMENT: "+stmt.op);
            }
        }
        String condition(Expr expr,String yes,String no,String trueOutcome,String falseOutcome,List<String> conditions) {
            return condition(expr,yes,no,trueOutcome,falseOutcome,conditions,null);
        }
        String condition(Expr expr,String yes,String no,String trueOutcome,String falseOutcome,List<String> conditions,SourceRef observedSource) {
            if(expr.op.equals("unary!") && observedSource==null)
                return condition(expr.args.get(0),no,yes,trueOutcome,falseOutcome,conditions,null);
            if(observedSource==null && (expr.op.equals("&&") || expr.op.equals("||"))) {
                int last=expr.args.size()-1;
                String next=condition(expr.args.get(last),yes,no,trueOutcome,falseOutcome,conditions,null);
                for(int i=last-1;i>=0;i--) {
                    SourceRef source=coverage==Coverage.BRANCH?expr.source.derived("short-circuit",i+1):null;
                    next=condition(expr.args.get(i),expr.op.equals("&&")?next:yes,
                        expr.op.equals("&&")?no:next,trueOutcome,falseOutcome,conditions,source);
                }
                return next;
            }
            // Non-short-circuit boolean operators need a separate expression-flow
            // lowering before their operands can count as MC/DC conditions.
            String from=id(expr.source,"condition");
            List<Edge> edges=new ArrayList<>(List.of(edge(from,yes,EdgeKind.TRUE,0,null,null,outcome(yes,trueOutcome,falseOutcome)),
                edge(from,no,EdgeKind.FALSE,1,null,null,outcome(no,trueOutcome,falseOutcome))));
            PreparedValue value=prepareValue(expr,from);
            addThrow(from,value.expression,edges);
            // Conversion is part of evaluating the Java atom, not a new source
            // control site. The independent probe observes the original atom.
            Expr atom=expr;
            while(atom.op.equals("convert"))atom=atom.args.get(0);
            SourceRef decision=observedSource!=null?observedSource:atom.source.derived("mcdc-condition",0);
            String node=put(expr.source,"condition",Kind.DECISION,decision,value.expression,edges);
            conditions.add(node);return value.entry;
        }
        private static final class PreparedValue {
            final Expr expression;final String entry;
            PreparedValue(Expr expression,String entry) {this.expression=expression;this.entry=entry;}
        }
        /** Reuse expression lowering for each consumer. Loop back/continue edges
         * target entry, not the final consumer, so effects recur on every test. */
        PreparedValue prepareValue(Expr expression,String consumer) {
            if(!containsControl(expression))return new PreparedValue(expression,consumer);
            SourceRef source=expression.source.derived("consumer-value",expressionTempOrdinal++);
            String local=source.nodeId;
            Expr captured=new Expr("variable",expression.sort,local,0,List.of(),source);
            String entry=lowerValue(expression,value->new Expr("assign",expression.sort,local,0,List.of(value),source),
                new Stmt("eval",expression,List.of(),expression.source),consumer);
            return new PreparedValue(captured,entry);
        }
        Boolean outcome(String target,String trueOutcome,String falseOutcome) {
            if(target.equals(trueOutcome))return true;
            if(target.equals(falseOutcome))return false;
            return null;
        }
        boolean controlledExpression(Expr expression) {
            return containsControl(expression);
        }
        String expressionStatement(Stmt statement,String next) {
            Expr root=statement.expression;boolean assignment=root.op.equals("assign");
            Expr control=assignment?root.args.get(0):root;
            return expressionFlow(control,value->assignment?new Expr(root.op,root.sort,root.variable,root.literal,
                List.of(value),root.source,root.valueType):value,statement,next);
        }
        interface Sink {Expr apply(Expr value);}
        Stmt evaluationStep(Stmt statement) {
            return new Stmt("eval",statement.expression,List.of(),statement.source);
        }
        String expressionFlow(Expr expression,Sink sink,Stmt statement,String next) {
            return lowerValue(expression, sink, statement, next);
        }
        /** Lower control-bearing descendants before evaluating their parent.
         * Each child is captured exactly once in a synthetic local, so the
         * eventual parent leaf retains Java's left-to-right evaluation order
         * without evaluating a nested conditional/logical expression twice. */
        String lowerValue(Expr expression,Sink sink,Stmt statement,String next) {
            if(expression.op.equals("?:")) {
                Sink promoted=value->sink.apply(new Expr("convert",expression.sort,"",0,List.of(value),
                    expression.source.derived("conditional-promotion",0),expression.valueType));
                String yes=lowerValue(expression.args.get(1),promoted,statement,next);
                String no=lowerValue(expression.args.get(2),promoted,statement,next);
                String from=id(expression.source,"ternary-condition");
                List<Edge> edges=new ArrayList<>(List.of(edge(from,yes,EdgeKind.TRUE,0,null,null,true),
                    edge(from,no,EdgeKind.FALSE,1,null,null,false)));
                String tempId=expression.source.nodeId+"/temporary/"+(expressionTempOrdinal++);
                SourceRef tempSource=expression.source.derived("ternary-condition-value",expressionTempOrdinal-1);
                Expr condition=new Expr("variable",expression.args.get(0).sort,tempId,0,List.of(),tempSource,
                    JavaPrimitive.carrier(expression.args.get(0).sort));
                String node=put(expression.source,"ternary-condition",Kind.DECISION,expression.source,condition,edges);
                String group=expression.source.nodeId+"/expression-decision";
                groups.put(group,new DecisionGroup(group,List.of(node),yes,no));
                return lowerValue(expression.args.get(0),value -> new Expr("assign",value.sort,tempId,0,
                    List.of(value),tempSource,JavaValueType.carrier(value.sort)),evaluationStep(statement),node);
            }
            if(expression.op.equals("&&") || expression.op.equals("||")) {
                Expr yesValue=new Expr("literal",Sort.BOOL,"",1,List.of(),expression.source.derived("logical-result-true",0));
                Expr noValue=new Expr("literal",Sort.BOOL,"",0,List.of(),expression.source.derived("logical-result-false",0));
                String yes=expressionLeaf(sink.apply(yesValue),statement,next,"logical-true");
                String no=expressionLeaf(sink.apply(noValue),statement,next,"logical-false");
                List<String> conditions=new ArrayList<>();String start=condition(expression,yes,no,yes,no,conditions);
                conditions.sort(Comparator.comparingInt((String value)->nodes.get(value).source.start).thenComparing(value->value));
                String group=expression.source.nodeId+"/expression-decision";
                groups.put(group,new DecisionGroup(group,conditions,yes,no));return start;
            }
            if(!containsControl(expression)) return expressionLeaf(sink.apply(expression),statement,next,"value");

            if(expression.op.startsWith("array-update:") && expression.args.size()==3) {
                // Capture base/index, then check/read the location BEFORE lowering RHS controls.
                Expr[] saved=new Expr[3];
                for(int i=0;i<3;i++) {
                    SourceRef source=expression.source.derived("element-location",expressionTempOrdinal++);
                    JavaValueType type=i==2?expression.valueType:expression.args.get(i).valueType;
                    saved[i]=new Expr("variable",type.sort,source.nodeId,0,List.of(),source,type);
                }
                Expr rhs=expression.args.get(2);
                String continuation=lowerValue(rhs,value->sink.apply(new Expr("array-update-saved:"+expression.op.substring(13),
                    expression.sort,"",0,List.of(saved[0],saved[1],saved[2],value),expression.source,expression.valueType)),statement,next);
                Expr read=new Expr("array-read",expression.sort,"",0,List.of(saved[0],saved[1]),expression.source,expression.valueType);
                continuation=expressionLeaf(new Expr("assign",read.sort,saved[2].variable,0,List.of(read),saved[2].source,read.valueType),
                    evaluationStep(statement),continuation,"element-read");
                for(int i=1;i>=0;i--) {
                    Expr temp=saved[i];String after=continuation;
                    continuation=lowerValue(expression.args.get(i),value->new Expr("assign",temp.sort,temp.variable,0,List.of(value),temp.source,temp.valueType),
                        evaluationStep(statement),after);
                }
                return continuation;
            }
            if(expression.op.equals("string+=")) {
                Expr old=new Expr("variable",Sort.REFERENCE,expression.variable,0,List.of(),expression.source.derived("compound-left",0),expression.valueType);
                Expr operation=new Expr("string-concat",Sort.REFERENCE,"",0,List.of(old,expression.args.get(0)),expression.source,expression.valueType);
                return lowerValue(operation,value->sink.apply(new Expr("assign",Sort.REFERENCE,expression.variable,0,List.of(value),expression.source,expression.valueType)),statement,next);
            }

            // JDT may store a left-associative chain as extended operands.
            // Finish each binary operation (including any exception) before
            // evaluating the next operand, preserving intermediate width.
            if(expression.args.size()>2 && !expression.op.startsWith("lib:") && !expression.op.startsWith("array-")) {
                Expr left=expression.args.get(0);
                for(int i=1;i<expression.args.size();i++) {
                    Expr right=expression.args.get(i);
                    Sort promoted=left.sort==Sort.BOOL?Sort.BOOL:
                        left.sort==Sort.INT64 || right.sort==Sort.INT64?Sort.INT64:Sort.INT32;
                    left=new Expr(expression.op,promoted,"",0,List.of(left,right),
                        expression.source.derived("left-associative",i),JavaPrimitive.carrier(promoted),
                        List.of(expression.operatorSources.get(i-1)));
                }
                return lowerValue(left,sink,statement,next);
            }

            // The local's old value is an operand evaluated before the RHS
            // (JLS 15.26.2), including when the RHS assigns that same local.
            if(Set.of("+=","-=","*=","/=","%=","&=","|=","^=","<<=",">>=",">>>=").contains(expression.op)) {
                Expr old=new Expr("variable",expression.sort,expression.variable,0,List.of(),
                    expression.source.derived("compound-left",0),expression.valueType);
                Expr operation=new Expr(expression.op.substring(0,expression.op.length()-1),expression.sort,"",0,
                    List.of(old,expression.args.get(0)),expression.source.derived("compound-operation",0),expression.valueType,List.of(expression.source));
                return lowerValue(operation,value->sink.apply(new Expr("assign",expression.sort,expression.variable,0,
                    List.of(value),expression.source,expression.valueType)),statement,next);
            }

            // Materialize every operand in source order. This is a domain
            // temporary, not a source variable or compiler handle.
            Expr[] captured=new Expr[expression.args.size()];
            List<String> tempIds=new ArrayList<>();
            List<SourceRef> tempSources=new ArrayList<>();
            for(int i=0;i<expression.args.size();i++) {
                Expr child=expression.args.get(i);
                String tempId=expression.source.nodeId+"/temporary/"+(expressionTempOrdinal++);
                SourceRef tempSource=expression.source.derived("nested-value",expressionTempOrdinal-1);
                Expr temp=new Expr("variable",child.sort,tempId,0,List.of(),tempSource,child.valueType);
                captured[i]=temp;
                tempIds.add(tempId);tempSources.add(tempSource);
            }
            List<Expr> args=new ArrayList<>();
            for(Expr arg:captured) args.add(arg);
            Expr rebuilt=new Expr(expression.op,expression.sort,expression.variable,expression.literal,args,
                    expression.source,expression.valueType,expression.operatorSources);
            String continuation=expressionLeaf(sink.apply(rebuilt),statement,next,"value");
            for(int i=expression.args.size()-1;i>=0;i--) {
                Expr child=expression.args.get(i);
                String tempId=tempIds.get(i);SourceRef tempSource=tempSources.get(i);
                String after=continuation;
                continuation=lowerValue(child,value -> new Expr("assign",child.sort,tempId,0,
                        List.of(value),tempSource,JavaValueType.carrier(value.sort)),evaluationStep(statement),after);
            }
            return continuation;
        }
        boolean containsControl(Expr expression) {
            if(expression.op.equals("?:") || expression.op.equals("&&") || expression.op.equals("||")) return true;
            for(Expr child:expression.args) if(containsControl(child)) return true;
            return false;
        }
        String expressionLeaf(Expr expression,Stmt statement,String next,String role) {
            SourceRef source=statement.source.derived("expression-"+role,expressionLeafOrdinal++);
            String from=id(source,statement.op);
            if(statement.op.equals("throw"))return throwStatement(from,source,expression);
            boolean returned=statement.op.equals("return");
            return put(source,statement.op,returned?Kind.RETURN:Kind.EVAL,null,expression,
                expressionEdges(from,expression,returned?exit:next,returned?EdgeKind.RETURN:EdgeKind.NORMAL));
        }
        String throwStatement(String from,SourceRef source,Expr expression) {
            return put(source,"throw",Kind.THROW_STATEMENT,null,expression,
                List.of(edge(from,exceptionalExit,EdgeKind.THROW,0,null,null)));
        }
        List<Edge> expressionEdges(String from,Expr expression,String normalTarget,EdgeKind normalKind) {
            List<Edge> edges=new ArrayList<>(List.of(edge(from,normalTarget,normalKind,0,null,null)));
            addThrow(from,expression,edges);return edges;
        }
        void addThrow(String from,Expr expression,List<Edge> edges) {
            if(mayThrow(expression))edges.add(edge(from,exceptionalExit,EdgeKind.THROW,edges.size(),null,
                expression.source.derived("arithmetic-exception",0)));
        }
        boolean mayThrow(Expr expression) {
            if(BoxedRecord.supported(expression.valueType.keyword) || expression.op.equals("convert") || expression.op.startsWith("lib:") ||
                    expression.op.equals("array-read") || expression.op.equals("array-length") ||
                    expression.op.equals("array-new") || expression.op.equals("array-write") ||
                    expression.op.startsWith("array-update:") || expression.op.startsWith("array-update-saved:") ||
                    expression.op.equals("unbox") || expression.op.equals("/") || expression.op.equals("%") ||
                    expression.op.equals("/=") || expression.op.equals("%="))return true;
            for(Expr child:expression.args)if(mayThrow(child))return true;
            return false;
        }
    }
}
