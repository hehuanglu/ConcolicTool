"""Source arguments and separately replayed witnesses for missing M2 goals.

No goal removal, receipt rewriting, solver-string proof or coverage upgrading.
"""
import json
from pathlib import Path
import sys
import run_m0 as h
import validate_a03_profile as a

PROOFS={
 'BranchControls#constants':('Java 11 JLS 4.12.4/15.28; final flag is true; both false outcomes are impossible.',
   ['flag?1:2','if(flag)return b;']),
 'BranchControls#effects':('a starts at 0; reaching ++a makes a=1; reaching a++ compares old a=1. Both predicates are true.',
   ['++a>0','a++>0']),
 'BranchControls#nested':('If x>0 the OR stops with a=0. Otherwise ++a is 1 and >0. The OR is always true; ++a>5 is never evaluated.',
   ['x>0 || ++a>0','++a>0','++a>5','(x>0 || ++a>0 || ++a>5) ? (a==0?7:a):9']),
 'CfgControls#labeledLoop':('Each outer activation resets j=0; first inner body makes j=1, then continue outer. Neither j==1 false nor inner loop false can be evaluated.',
   ['while(j<2) {j++;if(j==1)continue outer;r+=10;}','if(j==1)continue outer;','j==1']),
 'CfgControls#nested':('Outer case 1 establishes x=1. The inner selector x+1 equals 2 without overflow; inner default is impossible.',
   ['switch(x+1) {case 2:r=4;break;default:return 99;}']),
 'CfgControls#shortCircuit':('r starts at 0. For x<=0, negated && is true and OR stops. For x>0, ++r is 1>0, negation is false, then ++r is 2>1. Overall decision is always true; increment predicates cannot be false. Changing a condition cannot change that overall decision on any legal input.',
   ['if(!(x>0 && ++r>0) || ++r>1)return r+10;','++r>0','++r>1','x>0']),
 'CfgControls#whileFlow':('r advances 0->1->2->3. continue at 2 reevaluates true; break at 3 leaves the loop before a false condition evaluation.',
   ['while(r<3) {r++;if(r==2)continue;if(r==3)break;}']),
 'ConditionConsumers#logicalNegation':('The RHS is reached only after !(x>0), so x<=0 and x<2 is true. Its false edge and false decision outcome cannot occur.',
   ['x<2?true:false']),
 'NarrowStorage#byteBranch':('Declared byte parameter has range [-128,127]; promotion to int preserves its value. x>127 is impossible.',
   ['if (x > 127) return 9;']),
 'DefiniteAssignment#falseAssignment':('Reaching the last return means both x>0 and the assignment (b=x<0) were false. Therefore b is assigned false; the final ternary true branch and a changing final decision are impossible.',
   ['b?2:0']),
 'DefiniteAssignment#implicitFor':('Java 11 JLS 14.14.1: an absent basic-for condition is true. All executions leave through return or break; no false loop condition or changing loop decision can occur.',
   ['for(;;){if(x>0)break;return 0;}'])}

def proof_allowed(method,kind,text,edge_kind=None,group_text=None):
    if method not in PROOFS or text not in PROOFS[method][1]:return False
    if kind=='MCDC':
        return method!='CfgControls#shortCircuit' or group_text==PROOFS[method][1][0]
    if method=='BranchControls#nested' and text=='++a>5':return edge_kind in {'TRUE','FALSE'}
    if method=='CfgControls#shortCircuit' and text=='x>0':return False
    expected='DEFAULT' if method=='CfgControls#nested' else 'TRUE' if method in {
        'NarrowStorage#byteBranch','DefiniteAssignment#falseAssignment'} else 'FALSE'
    return edge_kind==expected

def validate(run,witness,output,bounded_oracle=None):
    records=[];counts={}
    for folder in sorted(p.parent for p in run.glob('*/run-status.json')):
        if not folder.name.endswith('-1'):continue
        report=json.loads((folder/'run-status.json').read_text());method=report['method'].split('(')[0]
        mode=dict(line.split('=',1) for line in (folder/'coverage-config.txt').read_text().splitlines())['coverage']
        nodes,edges,sites=a.read_graph(folder,mode);by_edge={e['id']:e for e in edges}
        mapping={line.split('\t')[0]:line.split('\t') for line in (folder/'cfg-source-map.txt').read_text().splitlines()}
        evidence=witness/'evidence'/method.replace('#','-')
        witnessed={}
        if (evidence/'mcdc-witnesses.txt').is_file():
            for line in (evidence/'mcdc-witnesses.txt').read_text().splitlines():
                parts=line.split('\t')
                if parts[0]=='WITNESS':witnessed[parts[1]+'|'+parts[2]]=line
            # These inputs are explicit source assertions, never rewritten seed results.
            assert (evidence/'oracle-spec.txt').is_file()
            for x in [0,1]:
                assert (evidence/f'input-{x}/branch-replay/trace-verdict.txt').read_text().startswith('PASS_SELECTED_CONTROL_EVENTS')
        items=[('EDGE',edge,nodes[by_edge[edge]['source']]) for edge in report['coverage']['unwitnessedEdgeIds']]
        items += [('MCDC',condition,nodes[condition.split('|')[1]]) for condition in report['coverage']['missingMcdcConditions']]
        for kind,goal,node in items:
            row=dict(run=folder.name,method=report['method'],kind=kind,goal=goal,sourceText=node['text'],
                origin=node['origin'],role=node['role'],sourceSha256=h.sha(folder/'snapshot'/node['file']))
            if kind=='EDGE':row['edgeKind']=by_edge[goal]['kind']
            else:
                origin=goal.split('|')[0].rsplit('/',1)[0]
                source=mapping[origin];start,length=map(int,source[5:7])
                row['groupSourceText']=a.source_span(folder,source[4],origin,start,length,snapshot=source[3])
            if method.startswith('BoundedQueue#'):
                assert report['boundedPaths'] and report['coverage']['bounded']
                source_oracle=bounded_oracle or h.ROOT/'acceptance/runs/m2-closure-20260927/bounded-source-oracle'
                assert json.loads((source_oracle/'replay/receipt.json').read_text())['exitCode']==0
                assert 'ORIGINAL_JAVA_BOUNDED_SOURCE_ASSERTIONS=10' in (source_oracle/'replay/stdout.txt').read_text()
                assert h.sha(source_oracle/'BoundedQueue.java')==row['sourceSha256']
                row.update(disposition='BOUNDED_COMPLETION_NOT_CLAIMED',argument='x<0 requires four body iterations; bound is three. Goals remain missing, not infeasible.',
                    evidence=str(folder/'run-status.json'),originalJavaOracle=str(source_oracle/'oracle-spec.json'))
            elif kind=='MCDC' and goal in witnessed:
                row.update(disposition='SEPARATE_SOURCE_INPUT_WITNESS',evidence=str(evidence/'mcdc-witnesses.txt'),witness=witnessed[goal])
            elif proof_allowed(method,kind,node['text'],row.get('edgeKind'),row.get('groupSourceText')):
                # Anchor the written proof to repository source bytes, not just an ID.
                source=next(p for p in (h.ROOT/'acceptance/fixtures').glob('*.java') if p.name==Path(node['file']).name)
                assert h.sha(source)==row['sourceSha256']
                row.update(disposition='SOURCE_ARGUMENT_REVIEWED_UNDER_DELEGATION',argument=PROOFS[method][0],
                    proofKind='SOURCE_AND_JAVA11_RULES_NOT_MECHANIZED_FULL_GRAPH_EQUIVALENCE',source=str(source))
            else:row.update(disposition='UNRESOLVED',argument='No source proof or independent witness attached.')
            records.append(row);counts[row['disposition']]=counts.get(row['disposition'],0)+1
    h.write(output,dict(schemaVersion=1,records=records,counts=counts,
        policy='KEEP_ORIGINAL_GOALS_AND_COVERAGE_STATUSES',review='ASSISTANT_UNDER_USER_TECHNICAL_DELEGATION',
        oracleStatus='SOURCE_REVIEW_NOT_USER_MILESTONE_SIGNOFF',fullM2='INCOMPLETE'))
    print(json.dumps(counts));return int(counts.get('UNRESOLVED',0)>0)
if __name__=='__main__':sys.exit(validate(Path(sys.argv[1]),Path(sys.argv[2]),Path(sys.argv[3]),Path(sys.argv[4]) if len(sys.argv)>4 else None))
