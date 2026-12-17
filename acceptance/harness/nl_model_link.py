"""Independent raw model -> typed prefix heap and assignment consistency.

Safe SMT evaluation lives in nl_smt_check, not a solver. Unknown syntax remains
explicit unsupported; this never proves source equivalence or Java correctness.
"""
import re

class LinkError(ValueError): pass

def expressions(text):
    # Raw model is data. Tokenize balanced S-expressions and quoted identifiers.
    tokens=[];i=0
    while i<len(text):
        c=text[i]
        if c.isspace():i+=1;continue
        if c==';':
            end=text.find('\n',i);i=len(text) if end<0 else end+1;continue
        if c in '()':tokens.append(c);i+=1;continue
        if c=='|':
            end=text.find('|',i+1)
            if end<0 or '\\' in text[i+1:end]:raise LinkError('malformed quoted raw model symbol')
            tokens.append(text[i+1:end]);i=end+1;continue
        if c=='"':raise LinkError('unsupported raw model string syntax')
        end=i
        while end<len(text) and not text[end].isspace() and text[end] not in '();':end+=1
        if end==i:raise LinkError('malformed raw model token')
        tokens.append(text[i:end]);i=end
    stack=[];roots=[]
    for token in tokens:
        if token=='(':
            node=[]
            (stack[-1] if stack else roots).append(node);stack.append(node)
        elif token==')':
            if not stack:raise LinkError('unbalanced raw model')
            stack.pop()
        else:(stack[-1] if stack else roots).append(token)
    if stack:raise LinkError('unbalanced raw model')
    return roots

def scalar_models(text):
    roots=expressions(text)
    if len(roots)==1 and isinstance(roots[0],list) and roots[0] and roots[0][0]=='model':roots=roots[0][1:]
    if not roots:raise LinkError('empty raw model')
    values={}
    for node in roots:
        if not isinstance(node,list) or len(node)!=5 or node[0]!='define-fun' or node[2]!=[]:raise LinkError('malformed raw model definition')
        name,sort,value=node[1],node[3],node[4]
        if not isinstance(name,str) or name in values:raise LinkError('duplicate raw model variable')
        if sort=='Bool' and value in ('true','false'):values[name]=('BOOL',int(value=='true'));continue
        if sort not in (['_','BitVec','32'],['_','BitVec','64']):
            values[name]=('UNSUPPORTED',None);continue
        width=int(sort[2]);number=None
        if isinstance(value,str) and re.fullmatch(r'#x[0-9a-fA-F]+',value):
            if len(value[2:])*4!=width:raise LinkError('raw model bit width')
            number=int(value[2:],16)
        elif isinstance(value,str) and re.fullmatch(r'#b[01]+',value):
            if len(value[2:])!=width:raise LinkError('raw model bit width')
            number=int(value[2:],2)
        elif isinstance(value,list) and len(value)==3 and value[0]=='_' and re.fullmatch(r'bv[0-9]+',str(value[1])) and value[2]==str(width):number=int(value[1][2:])
        if number is None or not 0<=number<1<<width:raise LinkError('unsupported raw model bit-vector expression')
        if number>=1<<(width-1):number-=1<<width
        values[name]=('INT'+str(width),number)
    return values

def _scalar_validate(root,prefix,read_json):
    q=prefix.get('queryId')
    if not isinstance(q,str) or not re.fullmatch(r'query-[0-9]+',q):raise LinkError('invalid raw model query')
    model=root/q/'model.txt'
    if not model.is_file() or model.is_symlink():raise LinkError('missing raw model')
    raw=scalar_models(model.read_text())
    typed=prefix.get('typedModel');concrete=prefix.get('concreteInput')
    if not isinstance(typed,dict) or not typed:raise LinkError('missing typed model')
    if not isinstance(concrete,dict) or set(typed)!=set(concrete):raise LinkError('typed model/concrete input keys differ')
    for name,value in typed.items():
        if not isinstance(value,dict) or value.get('sort') not in {'BOOL','INT32','INT64','REFERENCE'}:
            raise LinkError('unsupported typed model linkage: '+name)
        if name not in raw:raise LinkError('raw model variable missing: '+name)
        expected_sort='INT32' if value['sort']=='REFERENCE' else value['sort']
        if raw[name][0]!=expected_sort:raise LinkError('raw model sort disagreement: '+name)
        bits=value.get('bits')
        if not isinstance(bits,str) or not re.fullmatch(r'-?(0|[1-9][0-9]*)',bits):raise LinkError('typed model bits invalid: '+name)
        if raw[name][1]!=int(bits):raise LinkError('raw model/typed model disagreement: '+name)
        if concrete[name]!=value['sort']+':'+bits:raise LinkError('typed model/concrete input disagreement: '+name)
    from validate_replay_contract import graph
    input_path=root/'prefix-input-graph.json'
    if not input_path.is_file() or input_path.is_symlink():raise LinkError('missing input graph')
    try:decoded=graph(read_json(input_path))
    except (OSError,AssertionError,ValueError,KeyError,TypeError) as failure:raise LinkError('malformed input graph: '+str(failure))
    if decoded['nodes']:raise LinkError('unsupported input graph content linkage')
    if set(decoded['roots'])!=set(typed):raise LinkError('typed model/input graph root keys differ')
    for name,value in decoded['roots'].items():
        if name not in typed:raise LinkError('input graph root absent from typed model: '+name)
        expected='REFERENCE' if value['kind'] in {'NULL','REFERENCE'} else 'BOOL' if value['type']=='boolean' else 'INT64' if value['type']=='long' else 'INT32'
        bits='0' if value['kind']=='NULL' else value.get('bits',str(value.get('id','')).removeprefix('pool:'))
        if typed[name]['sort']!=expected or typed[name]['bits']!=bits:raise LinkError('typed model/input graph disagreement: '+name)
    return {'status':'SCALAR_RAW_TYPED_INPUT_LINKED','variables':len(typed),'queryId':q,'scope':'NO_CONSTRAINT_OR_JAVA_CORRECTNESS_CLAIM'}

def validate(root,prefix,read_json):
    typed=prefix.get('typedModel')
    has_heap=isinstance(typed,dict) and any(isinstance(v,dict) and (
        v.get('sort') in ('STRING_SEQ','CHAR16') or v.get('sort')=='REFERENCE' and v.get('bits')!='0') for v in typed.values())
    scalar=None if has_heap else _scalar_validate(root,prefix,read_json)
    from nl_prefix_link import verify
    strengthened=verify(root,prefix,read_json)
    if scalar is not None:
        return {**scalar,'assignment':strengthened['assignment'],
                'scope':'SCALAR_IDENTITY_AND_SMT_ASSIGNMENT;NO_SOURCE_OR_JAVA_EQUIVALENCE_PROOF'}
    return strengthened
