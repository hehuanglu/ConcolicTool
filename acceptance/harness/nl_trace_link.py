"""Per-input source/CFG/occurrence/Java trace join, separate from full-run gate."""
from nl_model_link import LinkError
from source_spans import source_span

def verify(root,path,outcome_kind):
    config=dict(line.split('=',1) for line in (root/'coverage-config.txt').read_text().splitlines())
    mode=config['coverage']
    if mode not in ('BRANCH','MCDC') or config.get('traceContract')!='CFG_CONTROL_SITES_V2': raise LinkError('trace configuration')
    mappings={}
    for line in (root/'cfg-source-map.txt').read_text().splitlines():
        node,origin,role,snapshot,file,start,length=line.split('\t')
        if node in mappings: raise LinkError('duplicate source mapping')
        text=source_span(root,file,node,int(start),int(length),snapshot=snapshot)
        mappings[node]=(origin,role,snapshot,file,int(start),int(length),text)
    nodes={};edges={};sites={};entry=normal=exceptional=None
    for line in (root/f'cfg-{mode}.txt').read_text().splitlines():
        cols=line.split('\t')
        if line.startswith('entry='):entry=line[6:]
        elif line.startswith('exit='):normal=line[5:]
        elif line.startswith('exceptionalExit='):exceptional=line[16:]
        elif cols[0]=='NODE':
            _,ident,kind,file,start,length,origin,role=cols
            if ident in nodes: raise LinkError('duplicate CFG node')
            base=ident.rsplit('/cfg/',1)[0]
            if base not in mappings or (origin,role,file,int(start),int(length))!=(mappings[base][0],mappings[base][1],mappings[base][3],mappings[base][4],mappings[base][5]): raise LinkError('CFG/source mapping disagreement')
            nodes[ident]=kind
        elif cols[0]=='EDGE':
            _,ident,start,end,kind,value,goal,taken=cols
            if ident in edges:raise LinkError('duplicate CFG edge')
            edges[ident]=(start,end,kind)
        elif cols[0]=='DECISION_SITE':
            _,ident,site=cols
            if ident in sites or site not in mappings: raise LinkError('CFG decision site/source mapping')
            sites[ident]=site
    if not {entry,normal,exceptional}<=nodes.keys(): raise LinkError('CFG endpoints missing')
    if any(start not in nodes or end not in nodes for start,end,kind in edges.values()): raise LinkError('CFG edge endpoint')
    for base,(origin,role,snapshot,file,start,length,text) in mappings.items():
        if origin not in mappings or mappings[origin][:6]!=(origin,'source',snapshot,file,start,length): raise LinkError('source origin mapping')
    site_lines=(root/'instrumented-source/branch-sites.txt').read_text().splitlines()[1:]
    excluded={line.split('\t')[1] for line in site_lines if line.startswith('EXCLUDED_CONSTANT\t')}
    implicit_array_loops=[line.split('\t')[1] for line in site_lines
                          if line.startswith('EXCLUDED_IMPLICIT_ARRAY_LOOP\t')]
    lowered_array_loops={site for node,site in sites.items()
                         if nodes[node]=='LOOP' and node==f'{site}/cfg/{mode}/for' and
                         mappings.get(site+'/foreach.condition/0', ())[:2]==(site,'foreach.condition')}
    if len(implicit_array_loops)!=len(lowered_array_loops) or set(implicit_array_loops)!=lowered_array_loops:
        raise LinkError('implicit array loop trace scope')
    excluded.update(implicit_array_loops)
    current=entry;wanted=[];visits={};occurrences=[]
    for ident in (path/'cfg-edge-trace.txt').read_text().splitlines():
        if ident not in edges or edges[ident][0]!=current:raise LinkError('per-input CFG edge chain')
        start,end,kind=edges[ident];visits[start]=visits.get(start,0)+1
        if start in sites and kind in ('TRUE','FALSE') and sites[start] not in excluded:
            wanted.append(sites[start]+'='+str(kind=='TRUE').lower())
            occurrences.append(dict(node=start,site=sites[start],occurrence=visits[start],taken=kind=='TRUE'))
        if nodes[start]=='SWITCH' and kind!='THROW':
            base=start.rsplit('/cfg/',1)[0]
            for alternate,(a,b,k) in edges.items():
                if a==start and k!='THROW':
                    event=base+'/switch-case/'+alternate.rsplit('/',1)[1]
                    wanted.append(event+'='+str(alternate==ident).lower())
                    occurrences.append(dict(node=start,site=event,occurrence=visits[start],taken=alternate==ident))
        current=end
    if current!=(exceptional if outcome_kind=='TARGET_EXCEPTION' else normal):raise LinkError('CFG outcome endpoint')
    replay=path/'branch-replay'
    actual=(replay/'branch-trace.txt').read_text().splitlines()
    if actual!=wanted or actual!=(replay/'expected-control-trace.txt').read_text().splitlines():raise LinkError('CFG/runtime control trace disagreement')
    if not (replay/'trace-verdict.txt').read_text().startswith('PASS_SELECTED_CONTROL_EVENTS'):raise LinkError('trace verdict')
    for kind in ('arithmetic','boolean-value','evaluation'):
        if (replay/(kind+'-trace.txt')).read_text()!=(replay/('expected-'+kind+'-trace.txt')).read_text():raise LinkError(kind+' runtime trace disagreement')
    return dict(status='SOURCE_CFG_OCCURRENCE_SELECTED_JAVA_TRACE_LINKED',mode=mode,sourceMappings=len(mappings),occurrences=occurrences,
        scope='PER_INPUT_ONLY;NOT_FINAL_GOAL_ACCOUNTING_OR_FULL_RUN_GATE')
