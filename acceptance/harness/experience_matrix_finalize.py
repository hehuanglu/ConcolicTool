"""Pure assembly of frozen static capability evidence; never invokes any target."""
import copy,json
from collections import Counter
from experience_session import BASE
import run_m0 as h

def assemble(initial,dispositions,build):
    result=copy.deepcopy(initial);result['revision']='experience-capability-matrix-v2'
    receiver=json.loads((BASE/'receiver-binding-audit/summary.json').read_text())
    contracts=json.loads((BASE/'typed-boundary-contract-review-v2.json').read_text())
    typed={r['callSiteId']:r for r in contracts['rows']}
    old={(r['declarationId'].rsplit(':',1)[0],r['start'],r.get('bindingId')):r for r in initial['exactApiMatrix']}
    current={};calls=[]
    for c in receiver['calls']:
        row=copy.deepcopy(c);key=(c['file'],c['start'],c.get('bindingId'));before=old.get(key)
        row['declarationId']=before['declarationId'] if before else c['file']+':INITIALIZATION:'+c['callSiteId']
        row['initialSurveyModel']=before.get('model') if before else 'INITIALIZATION_CALL_RECORDED_IN_FIELD_PREREQUISITES'
        row['typedBoundaryContract']=typed[c['callSiteId']]
        row['maturity']='UNSUPPORTED_NO_INLINE_HEAP_OR_MOCK_RULE' if c['model']=='UNSUPPORTED' else 'GATED_SCOPED_LIBRARY_MODEL;PER_DATA_RUNTIME_PENDING'
        current[key]=row;calls.append(row)
    final={d['declarationId']:d for d in dispositions}
    for d in result['declarations']:
        d['initialDisposition']=d['disposition'];d['initialLowering']=d['lowering'];d['initialReasons']=copy.deepcopy(d['reasons'])
        d['finalDisposition']=final[d['declarationId']]['disposition']
        d['finalReasons']=final[d['declarationId']]['reasons']
        d['disposition']=d['finalDisposition'];d['reasons']=copy.deepcopy(d['finalReasons'])
        d['calls']=[copy.deepcopy(current[(d['file'],c['start'],c.get('bindingId'))]) for c in d['calls']]
        if d['finalDisposition']=='RUN':
            d['lowering']='FINAL_STATIC_LOWERING_CFG_INSTRUMENTATION_AND_JAVA11_COMPILE_SUPPORTED'
            d['finalFrozenGoals']=copy.deepcopy(final[d['declarationId']]['modes'])
            d['initialGoals']=copy.deepcopy(d.get('goals'));d['goals']=copy.deepcopy(d['finalFrozenGoals'])
            d['maturity']='EXACT_BUILD_SCOPED_GATE_AND_STATIC_ENTRY_READY;DATA_RUNTIME_NOT_YET_OBSERVED'
        else:d['maturity']='DEFERRED_OR_UNSUPPORTED;NO_ENTRY_RUNTIME_CERTIFICATION'
    for f in result['files']:
        for field in f['fields']:
            field['disposition']='SCOPED_PRIMITIVE_CONSTANT_DECLARATION_NOT_ENTRY' if field['static'] and field['kind']=='PRIMITIVE_COMPILE_TIME_CONSTANT' else 'SKIP_HARD_GENERAL_FIELD_STATE_NOT_ENTRY'
        for initializer in f['initializers']:initializer['disposition']='SKIP_HARD_INITIALIZATION_RUNTIME_POLICY_UNVERIFIED'
    for row in result['fieldMockMatrix']:
        if row.get('kind')=='PRIMITIVE_COMPILE_TIME_CONSTANT':row['capability']='SCOPED_GATED_STATIC_RESOLVED_PRIMITIVE_CONSTANT;EXPRESSION_QUALIFIER_GUARD'
    result['initialExactApiMatrixSha256']=h.sha(BASE/'capability-matrix-v1.json')
    result['exactApiMatrix']=calls;result['finalDispositions']=copy.deepcopy(dispositions)
    result['receiverBindingAndInitializationFieldUses']=receiver['fieldUsesIncludingInitialization']
    result['supplementalAuditHashes']={str(p):h.sha(p) for p in [BASE/'receiver-binding-audit/summary.json',
        BASE/'typed-boundary-contract-review-v2.json',BASE/'string-derived-alias-policy-review.json',
        BASE/'boundary-audit-v1.json',BASE/'parameter-local-graph-matrix.json']}
    result['finalBuildSourceInventorySha256']=h.sha(build/'source-hashes.json')
    result['maturityPolicy']='INITIAL_FULL_BINDING_SURVEY_RETAINED;FINAL_EXACT_RECEIVER_BINDINGS_AND_SELECTED_STATIC_LOWERING_COMPILE_CFG;GATED_BUILD;UNSUPPORTED_BOUNDARIES_DEFERRED'
    result['initialSummary']=copy.deepcopy(initial['summary'])
    result['summary']=dict(javaFiles=len(result['files']),nonJavaFiles=len(result['nonJavaFiles']),declarations=len(dispositions),
        dispositions=dict(Counter(d['disposition'] for d in dispositions)),exactCallBoundaries=len(calls),
        initializationCallsWithUnverifiedExpressionType=contracts['unverifiedInitializationExpressionTypes'])
    return result
