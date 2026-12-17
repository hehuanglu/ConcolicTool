"""Versioned declaration/conversion/API/state survey from JDT binding artifacts."""
from pathlib import Path
from collections import Counter
import copy,json,sys
import run_m0 as h
from experience_session import BASE,ROOT

SMALL={
 'prob_0008#myAtoi(Ljava/lang/String;)I':'RESOLVED_PRIMITIVE_CONSTANT',
 'com.thealgorithms.strings.CharactersSame#isAllCharactersSame(Ljava/lang/String;)Z':'STRING_IS_EMPTY',
 'SplitStringIntoFourDistinctStrings#isPossible(Ljava/lang/String;)Z':'STRING_SUBSTRING_FROM'}

def survey():
    files=[];methods=[];apis=[];fields=[]
    inventories=sorted((BASE/'survey').glob('*/inventory.json'))
    assert len(inventories)==6
    for p in inventories:
        data=json.loads(p.read_text())
        for source in data['files']:
            f=copy.deepcopy(source);f['group']=p.parent.name
            original=ROOT/'original-tool/experienceData'/f['file'];copied=BASE/'data-copy'/f['file']
            f['sourceSha256']=h.sha(original);assert h.sha(copied)==f['sourceSha256']
            f['rawInventory']=str(p.relative_to(ROOT));f['snapshotId']=data['snapshotId']
            f['methodIds']=[]
            for ordinal,m in enumerate(f.pop('methods')):
                row=copy.deepcopy(m);row.update(file=f['file'],group=f['group'],sourceSha256=f['sourceSha256'],
                    declarationId=f['file']+':'+str(m['start']),rawInventory=f['rawInventory'])
                f['methodIds'].append(row['declarationId'])
                for use in row['fieldUses']:
                    # JDT synthetic array.length has no declaring class; the
                    # exact lowerer handles the bound array receiver separately.
                    if use['owner']=='UNRESOLVED' and use['name']=='length':
                        use['kind']='ARRAY_LENGTH';use['normalization']='JDT synthetic array.length; not object/global field state'
                    fields.append(dict(declarationId=row['declarationId'],**use))
                for call in row['calls']:
                    call['typedResultContract']=dict(type=call.get('return'),null='POSSIBLE_FOR_REFERENCE' if call.get('return','') not in ['void','boolean','byte','short','char','int','long','float','double'] else 'NOT_A_REFERENCE',
                        alias='SCOPED_MODEL_POLICY' if call.get('model') not in ['UNSUPPORTED','UNSUPPORTED_CONSTRUCTOR','UNSUPPORTED_SUPER'] else 'UNVERIFIED_NO_RULE',
                        exception='SCOPED_JAVA11_MODEL' if call.get('model') not in ['UNSUPPORTED','UNSUPPORTED_CONSTRUCTOR','UNSUPPORTED_SUPER'] else 'UNVERIFIED_NO_RULE')
                    apis.append(dict(declarationId=row['declarationId'],**call))
                ordered=sorted(row['calls'],key=lambda c:(c['start']+c['length'],-c['start']))
                row['staticCallOrder']=[dict(start=c['start'],selector=c.get('selector'),astKind=c['astKind']) for c in ordered]
                row['callOrderPolicy']='Java lexical postorder of nested receiver/arguments; branches exclusive; loop sites repeat dynamically. No runtime call-order claim for unsupported calls.'
                reasons=[]
                if row['constructor']:reasons.append('CONSTRUCTOR_PREREQUISITE_NOT_ENTRY')
                elif row.get('name')=='main':reasons.append('MAIN_OUTSIDE_BENCHMARK_ENTRY_PROFILE')
                elif not row.get('hasBody'):reasons.append('NO_BODY')
                elif not row.get('resolved'):reasons.append('UNRESOLVED_DECLARATION_BINDING')
                elif row.get('modifiers',0)&2:reasons.append('PRIVATE_ENTRY_ACCESS_UNSUPPORTED; helper remains inventoried')
                if f['problems']:reasons.append('JAVA_COMPILE_ERROR_IN_REQUIRED_SOURCE_FILE')
                state=[x for x in row['fieldUses'] if x['kind'] not in ['ARRAY_LENGTH','PRIMITIVE_COMPILE_TIME_CONSTANT']]
                if state:reasons.extend(sorted({x['kind']+': '+x['owner']+'#'+x['name'] for x in state}))
                unsupported=[c for c in row['calls'] if c.get('model','').startswith('UNSUPPORTED')]
                for c in unsupported:
                    if row.get('selector') in SMALL and c.get('selector') in ['java.lang.String#isEmpty()Z','java.lang.String#substring(I)Ljava/lang/String;']:continue
                    reasons.append('CALL_BOUNDARY_NO_MODEL_INLINE_MOCK_RULE: '+str(c.get('selector','UNRESOLVED')))
                if row.get('selector') not in SMALL and row['lowering']=='UNSUPPORTED':reasons.append(row.get('loweringDiagnostic','LOWERING_UNSUPPORTED'))
                # Class initialization is reached for static and instance entry;
                # instance initializers/constructors are reached only by instance.
                prereq=[]
                for initializer in f['initializers']:
                    if initializer['static'] or not row.get('static'):prereq.append(dict(kind='INITIALIZER_BLOCK',**initializer))
                for field in f['fields']:
                    if (field['static'] or not row.get('static')) and field['initializerCalls']:
                        prereq.append(dict(kind='FIELD_INITIALIZER_CALLS',field=field))
                if not row.get('static') and not row['constructor']:
                    for ctor in source['methods']:
                        if ctor['constructor'] and ctor.get('owner')==row.get('owner') and not ctor.get('params'):
                            if ctor['calls'] or ctor['fieldUses'] or any(k in ctor['syntax'] for k in ['Assignment','ThrowStatement','TryStatement']):
                                prereq.append(dict(kind='CONSTRUCTOR_BODY_UNVERIFIED',declarationId=f['file']+':'+str(ctor['start'])))
                row['initializationPrerequisites']=prereq
                if prereq:reasons.append('INITIALIZATION_RUNTIME_POLICY_OR_STATE_UNVERIFIED')
                row['dependencyClosure']=dict(compileFiles=[f['file']],exactCalls=[c.get('selector') for c in row['calls']],
                    helperCalls=[c for c in row['calls'] if c.get('owner','').split('.')[0] not in ['java','javax'] and c.get('model')=='UNSUPPORTED'],
                    runtimePrerequisites=prereq,policy='No arbitrary helper execution/inline/mock. Full source file retained for Java compile; unrelated semantic diagnostics separately scoped.')
                if reasons:
                    row['disposition']='UNRESOLVED' if 'UNRESOLVED_DECLARATION_BINDING' in reasons else 'INPUT_ERROR' if f['problems'] else 'SKIP_HARD'
                else:row['disposition']='ADAPT_SMALL' if row.get('selector') in SMALL else 'RUN_CANDIDATE'
                row['reasons']=list(dict.fromkeys(reasons)) or [SMALL.get(row.get('selector'),'Current resolved lowering and typed codec profile; eligibility pending final build')]
                row['maturity']='UNSUPPORTED' if row['disposition']=='SKIP_HARD' else 'UNVERIFIED'
                methods.append(row)
            f['disposition']='INVENTORIED_ALL_DECLARATIONS';files.append(f)
    assert len(files)==141 and len(methods)==272
    nonjava=[dict(file=str(p.relative_to(BASE/'data-copy')),sha256=h.sha(p),disposition='NON_JAVA_PRESERVED_NOT_TARGET') for p in sorted((BASE/'data-copy').rglob('*')) if p.is_file() and p.suffix!='.java']
    mockRows=[]
    for kind in ['PRIMITIVE_COMPILE_TIME_CONSTANT','STATIC_STATE','INSTANCE_STATE','ARRAY_LENGTH']:
        use=[r for r in fields if r['kind']==kind];mockRows.append(dict(kind=kind,status='PRESENT' if use else 'NOT_PRESENT',uses=use,capability='SMALL_ADAPT' if kind=='PRIMITIVE_COMPILE_TIME_CONSTANT' else 'VALIDATED_SCOPED' if kind=='ARRAY_LENGTH' else 'DESIGN_ONLY_DEFERRED'))
    for kind,predicate in [('STATIC_CALL',lambda c:c.get('static')),('INSTANCE_CALL',lambda c:not c.get('static')),('MOCKITO_API',lambda c:c.get('owner','').startswith('org.mockito.')),('CONSTRUCTOR',lambda c:c.get('astKind')=='ClassInstanceCreation')]:
        use=[r for r in apis if predicate(r)];mockRows.append(dict(kind=kind,status='PRESENT' if use else 'NOT_PRESENT',calls=use))
    result=dict(schemaVersion=1,revision='experience-capability-matrix-v1',surveyPolicy='FULL_JDT_BATCH_BINDINGS_NO_TARGET_EXECUTION',
        files=files,nonJavaFiles=nonjava,declarations=methods,exactApiMatrix=apis,fieldMockMatrix=mockRows,
        mockPolicy=dict(finaltool='DESIGN_ONLY_NO_PIPELINE',rules=[],runtimeProbe='NOT_SELECTED_NO_EXISTING_FINALTOOL_CONTRACT',legacy='SOURCE_GENERATION_EXISTS_NOT_FINALTOOL_RUNTIME_EVIDENCE',
            typedResultNullExceptionAlias='UNVERIFIED_FOR_UNMODELED_BOUNDARIES',policy='LIBRARY_MODEL_THEN_SCOPED_INLINE_THEN_EXPLICIT_MOCK_RULE_THEN_UNSUPPORTED'),
        summary=dict(javaFiles=len(files),nonJavaFiles=len(nonjava),declarations=len(methods),dispositions=dict(Counter(m['disposition'] for m in methods)),smallChanges=SMALL))
    h.write(BASE/'capability-matrix-v1.json',result);print(json.dumps(result['summary'],ensure_ascii=False))

if __name__=='__main__':survey()
