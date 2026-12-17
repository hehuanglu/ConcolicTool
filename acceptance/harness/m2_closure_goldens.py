"""Source/JLS-authored contracts for the remaining pinned matrix configurations."""
from pathlib import Path
import json
import run_m0 as h

ROOT=Path(__file__).resolve().parents[2]
out=ROOT/'acceptance/runs/m2-closure-20260927'
profile=json.loads((ROOT/'acceptance/profiles/m2-a03-candidate-v3.json').read_text())
def node(kind,text,edges,exact=True):return dict(kind=kind,**{('exact' if exact else 'contains'):text},outgoing=edges)
def add(id,selector,source,method,nodes,modes=('BRANCH',),predicates=(),throws=0):
    profile['cases'].append(dict(id=id,selector=selector,source=source,method=method,modes=list(modes),
        rules=['JLS 14','JLS 15.7','JLS 15.17-15.26'],nodes=nodes,measuredPredicates=list(predicates),minThrowEdges=throws))
tf=['TRUE','FALSE']
cfg='acceptance/fixtures/CfgControls.java';cond='acceptance/fixtures/ConditionConsumers.java'
add('closure-branch-nested','branch-nested-*','acceptance/fixtures/BranchControls.java','BranchControls#nested(I)I',
    [node('DECISION','(x>0 || ++a>0 || ++a>5) ? (a==0?7:a):9',tf)])
for mode in ['BRANCH','MCDC']:
    add('closure-mcdc-pair-'+mode,'cfg-'+mode+'-mcdcPair-*',cfg,'CfgControls#mcdcPair(I)I',
        [node('DECISION','if (x > 0 && x < 10) return 1;',tf)] if mode=='BRANCH' else
        [node('DECISION',p,tf) for p in ['x > 0','x < 10']],(mode,),['x > 0','x < 10'] if mode=='MCDC' else [])
for method,nodes in [('sameOutput',[node('SWITCH','switch(x) {case 1:return 1;default:return 1;}',['CASE','DEFAULT'])]),
    ('nested',[node('SWITCH','switch(x)', ['CASE','DEFAULT'],False),node('SWITCH','switch(x+1) {case 2:r=4;break;default:return 99;}',['CASE','DEFAULT'])]),
    ('selectorException',[node('SWITCH','switch(10/x)', ['CASE','DEFAULT','THROW'],False)])]:
    add('closure-cfg-'+method,'cfg-*-'+method+'-*',cfg,'CfgControls#'+method+'(I)I',nodes,('BRANCH','MCDC'),throws=int(method=='selectorException'))
for method,nodes,predicates,throws in [
    ('incompleteDecision',[node('DECISION','10/(x-1)>0',['TRUE','FALSE','THROW'])],['x>0','10/(x-1)>0'],1),
    ('logicalNegation',[node('RETURN','return 7;',['RETURN']),node('RETURN','return 9;',['RETURN'])],[],0),
    ('nestedLogical',[node('DECISION','(x>0 && x<3 && (x==1?true:false))?7:9',tf)],[],0),
    ('ternaryCondition',[node('DECISION','(x>0?1:0)>0?7:9',tf),node('DECISION','x>0?1:0',tf)],['x>0'],0)]:
    add('closure-condition-'+method,'condition-*-'+method+'-*',cond,'ConditionConsumers#'+method+'(I)I',nodes,
        ('BRANCH','MCDC'),predicates,throws)
long='acceptance/fixtures/LongExpressions.java'
for method,descriptor,kind,text,edges in [
    ('overflow','(J)Z','RETURN','return x + 1 < x;',['RETURN']),
    ('mixed','(IJ)J','RETURN','return x + 1 + y;',['RETURN']),
    ('division','(J)J','RETURN','return -9223372036854775808L / x;',['RETURN','THROW']),
    ('shift','(JI)J','RETURN','return x >>> distance;',['RETURN']),
    ('narrowing','(J)I','DECISION','y < 0 ? (byte)y : (char)y',tf),
    ('conditional','(IJ)J','DECISION','x > 0 ? x : y',tf)]:
    add('closure-long-'+method,'long-'+method+'-*',long,'LongExpressions#'+method+descriptor,
        [node(kind,text,edges)],throws=int(method=='division'))
for method,text in [('byteBranch','(byte)x < 0 ? 1 : 0'),('shortBranch','(short)x < 0 ? 1 : 0'),
                    ('charBranch','(char)x > 32767 ? 1 : 0'),('effects','result > 32767 ? result + x : result - x')]:
    add('closure-narrow-'+method,'narrow-'+method+'-*','acceptance/fixtures/NarrowingExpressions.java',
        'NarrowingExpressions#'+method+'(I)I',[node('DECISION',text,tf)])
add('closure-primitive-basic','primitive-basic-*','corpus/primitive/primitive-basic/input.java','PrimitiveBasic#classify(IZ)I',
    [node('DECISION','x > 10 ? 1 : -1',tf)])
add('closure-primitive-overflow','primitive-overflow-*','corpus/primitive/primitive-overflow/input.java','PrimitiveOverflow#overflow(I)I',
    [node('DECISION','y < x ? 1 : 0',tf)])
for method in ['value','exception']:
    add('closure-queue-'+method,'queue-*-'+method+'-*','acceptance/fixtures/BoundedQueue.java','BoundedQueue#'+method+'(I)I',
        [node('LOOP','while (i < 4) i++;',tf)],('BRANCH','MCDC'))
storage='acceptance/fixtures/NarrowStorage.java'
for method,descriptor,kind,text,edges in [
    ('byteStep','(B)B','RETURN','return ++x;',['RETURN']),
    ('byteBranch','(B)I','DECISION','++x < 0 ? 1 : 0',tf),
    ('shortStep','(S)S','RETURN','return x;',['RETURN']),
    ('charStep','(C)C','RETURN','return x;',['RETURN']),
    ('locals','(I)I','DECISION','b < 0 ? before + b : before - b',tf),
    ('guarded','(SC)C','RETURN','return c;',['RETURN'])]:
    add('closure-storage-'+method,'storage-'+method+'-*',storage,'NarrowStorage#'+method+descriptor,[node(kind,text,edges)])
profile.update(revision='m2-a03-closure-v4',scope='Source-derived structural contracts across all 88 pinned primitive configurations; not full graph equivalence',
    technicalReview='ASSISTANT_REVIEWED_UNDER_USER_DELEGATION',decisionSource='acceptance/M2_CLOSURE_CHANGE.md',
    decisionSha256=h.sha(ROOT/'acceptance/M2_CLOSURE_CHANGE.md'),
    deferred=['Full graph equivalence','Unwitnessed goals without source proof','Enhanced-for/heap in M4','References/null in M3'])
profile['sourceHashes']={name:h.sha(ROOT/name) for name in sorted({c['source'] for c in profile['cases']})}
h.write(out/'full-golden-v4.json',profile)
print('SOURCE_DERIVED_GOLDEN_GROUPS='+str(len(profile['cases'])))
