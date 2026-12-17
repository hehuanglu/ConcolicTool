"""Read-only evaluation of emitted SMT under an independently decoded model.

No solver, Java, shell or eval. Unknown syntax and underspecified operations
fail closed. This verifies an assignment, never UNSAT or Java equivalence.
"""
from dataclasses import dataclass
import re
from nl_model_link import expressions, LinkError

class Unsupported(LinkError): pass

@dataclass(frozen=True)
class BV:
    width: int
    bits: int
    def __post_init__(self):
        if self.width < 1 or not 0 <= self.bits < 1 << self.width:
            raise LinkError('bit-vector range')
    @property
    def signed(self):
        return self.bits - (1 << self.width) if self.bits >> (self.width - 1) else self.bits

@dataclass(frozen=True)
class Array:
    default: object
    stores: tuple = ()
    def select(self, key):
        for k, v in reversed(self.stores):
            if k == key: return v
        return self.default

@dataclass(frozen=True)
class Function:
    parameters: tuple
    body: object

def sort(node):
    if node in ('Bool', 'Int'): return node
    if isinstance(node, list):
        if len(node)==3 and node[:2]==['_', 'BitVec']:
            width=int(node[2])
            if width not in (8,16,32,64,128): raise Unsupported('bit-vector sort')
            return ('BV', width)
        if node==['Seq', ['_', 'BitVec', '16']]: return ('SEQ16',)
        if len(node)==3 and node[0]=='Array': return ('ARRAY',sort(node[1]),sort(node[2]))
    raise Unsupported('SMT sort: '+str(node))

def typed(value, wanted):
    if wanted=='Bool': return type(value)==bool
    if wanted=='Int': return type(value)==int
    if wanted[0]=='BV': return isinstance(value,BV) and value.width==wanted[1]
    if wanted[0]=='SEQ16': return isinstance(value,tuple) and all(isinstance(v,BV) and v.width==16 for v in value)
    if wanted[0]=='ARRAY': return isinstance(value,Array) and typed(value.default,wanted[2]) and all(typed(k,wanted[1]) and typed(v,wanted[2]) for k,v in value.stores)
    return False

def boolean(value):
    if type(value)!=bool: raise LinkError('expected SMT Bool')
    return value

def integer(value):
    if type(value)!=int: raise LinkError('expected SMT Int')
    return value

def auxiliary_sort(node, parameters):
    """Type-check the finite ite/equality tables emitted for seq.nth_u.

    No recursion, application of another function, or arbitrary model program.
    """
    if isinstance(node,str) and node in parameters: return parameters[node]
    if isinstance(node,list) and node:
        op=node[0]
        if op=='ite' and len(node)==4:
            condition=auxiliary_sort(node[1],parameters)
            yes,no=auxiliary_sort(node[2],parameters),auxiliary_sort(node[3],parameters)
            if condition!='Bool' or yes!=no: raise LinkError('auxiliary ite sorts')
            return yes
        if op in ('and','or','not'):
            if op=='not' and len(node)!=2: raise LinkError('auxiliary not arity')
            if any(auxiliary_sort(v,parameters)!='Bool' for v in node[1:]): raise LinkError('auxiliary Boolean sorts')
            return 'Bool'
        if op=='=' and len(node)>=3:
            sorts=[auxiliary_sort(v,parameters) for v in node[1:]]
            if any(s!=sorts[0] for s in sorts): raise LinkError('auxiliary equality sorts')
            return 'Bool'
    value=evaluate(node,{})
    if type(value)==bool: return 'Bool'
    if type(value)==int: return 'Int'
    if isinstance(value,BV): return ('BV',value.width)
    if typed(value,('SEQ16',)): return ('SEQ16',)
    raise Unsupported('auxiliary model body')

def evaluate(node, env):
    if isinstance(node,str):
        if node=='true': return True
        if node=='false': return False
        if re.fullmatch(r'#x[0-9a-fA-F]+',node): return BV(4*(len(node)-2),int(node[2:],16))
        if re.fullmatch(r'#b[01]+',node): return BV(len(node)-2,int(node[2:],2))
        if re.fullmatch(r'[0-9]+',node): return int(node)
        if node in env: return env[node]
        raise Unsupported('unbound SMT symbol: '+node)
    if not isinstance(node,list) or not node: raise LinkError('invalid SMT expression')
    op=node[0]
    if op=='_' and len(node)==3 and re.fullmatch(r'bv[0-9]+',str(node[1])):
        return BV(int(node[2]),int(node[1][2:]))
    if op=='as' and len(node)==3 and node[1]=='seq.empty' and sort(node[2])==('SEQ16',): return ()
    if op=='let':
        if len(node)!=3 or not isinstance(node[1],list): raise LinkError('malformed let')
        local={}
        for binding in node[1]:
            if not isinstance(binding,list) or len(binding)!=2 or not isinstance(binding[0],str) or binding[0] in local: raise LinkError('malformed let binding')
            # SMT let bindings are simultaneous, not sequential.
            local[binding[0]]=evaluate(binding[1],env)
        return evaluate(node[2],{**env,**local})
    if op=='ite':
        if len(node)!=4: raise LinkError('ite arity')
        # Evaluate both arms: unknown unselected syntax is not certified.
        condition=boolean(evaluate(node[1],env));yes=evaluate(node[2],env);no=evaluate(node[3],env)
        if type(yes)!=type(no) or isinstance(yes,BV) and yes.width!=no.width: raise LinkError('ite sorts')
        return yes if condition else no
    if isinstance(op,list):
        if len(op)==3 and op[:1]==['_'] and op[1] in ('int_to_bv','int2bv') and len(node)==2:
            width=int(op[2]);value=integer(evaluate(node[1],env))
            if not 1<=width<=128: raise Unsupported('integer-to-BV width')
            return BV(width,value&((1<<width)-1))
        if op[:2]==['as','const'] and len(op)==3 and len(node)==2:
            wanted=sort(op[2]);value=evaluate(node[1],env)
            if wanted[0]!='ARRAY' or not typed(value,wanted[2]): raise LinkError('const array sort')
            return Array(value)
        if op[:2]==['_','extract'] and len(op)==4 and len(node)==2:
            value=evaluate(node[1],env);high,low=int(op[2]),int(op[3])
            if not isinstance(value,BV) or not 0<=low<=high<value.width: raise LinkError('extract range')
            return BV(high-low+1,(value.bits>>low)&((1<<(high-low+1))-1))
        if len(op)==3 and op[0]=='_' and op[1] in ('zero_extend','sign_extend') and len(node)==2:
            value=evaluate(node[1],env);extra=int(op[2])
            if not isinstance(value,BV) or extra<0: raise LinkError('extend sort')
            width=value.width+extra
            return BV(width,(value.signed if op[1]=='sign_extend' else value.bits)&((1<<width)-1))
        raise Unsupported('indexed SMT operation: '+str(op))
    args=[evaluate(a,env) for a in node[1:]]
    if op in ('and','or','xor','not','=>'):
        bs=[boolean(v) for v in args]
        if op=='and': return all(bs)
        if op=='or': return any(bs)
        if op=='xor' and len(bs)==2: return bs[0]!=bs[1]
        if op=='not' and len(bs)==1: return not bs[0]
        if op=='=>' and len(bs)==2: return not bs[0] or bs[1]
        raise LinkError('Boolean arity')
    if op in ('=','distinct'):
        if len(args)<2 or any(type(v)!=type(args[0]) or isinstance(v,BV) and v.width!=args[0].width for v in args): raise LinkError('equality sorts/arity')
        if any(isinstance(v,Array) for v in args): raise Unsupported('extensional array equality')
        return all(v==args[0] for v in args[1:]) if op=='=' else len(set(args))==len(args)
    if op in ('+','-','*','<','<=','>','>=','div','mod'):
        ns=[integer(v) for v in args]
        if op=='+' and ns: return sum(ns)
        if op=='-' and len(ns)==1: return -ns[0]
        if op=='-' and len(ns)==2: return ns[0]-ns[1]
        if op=='*' and len(ns)==2: return ns[0]*ns[1]
        if op in ('div','mod') and len(ns)==2:
            if ns[1]==0: raise Unsupported('underspecified integer division by zero')
            remainder=ns[0]%abs(ns[1])
            return remainder if op=='mod' else (ns[0]-remainder)//ns[1]
        if len(ns)==2 and op in ('<','<=','>','>='):
            return {'<':ns[0]<ns[1],'<=':ns[0]<=ns[1],'>':ns[0]>ns[1],'>=':ns[0]>=ns[1]}[op]
        raise Unsupported('integer operation/arity: '+op)
    if op=='seq.unit' and len(args)==1 and isinstance(args[0],BV) and args[0].width==16: return (args[0],)
    if op in ('seq.++','seq.len','seq.nth','seq.extract'):
        sequence=args[0]
        if not typed(sequence,('SEQ16',)): raise LinkError('sequence sort')
        if op=='seq.++' and all(typed(v,('SEQ16',)) for v in args): return sum(args,())
        if op=='seq.len' and len(args)==1: return len(sequence)
        if op=='seq.nth' and len(args)==2:
            index=integer(args[1])
            if not 0<=index<len(sequence):
                auxiliary=env.get('seq.nth_u')
                if not isinstance(auxiliary,Function): raise Unsupported('underspecified out-of-range seq.nth')
                local=dict(env)
                local.update({auxiliary.parameters[0]:sequence,auxiliary.parameters[1]:index})
                result=evaluate(auxiliary.body,local)
                if not typed(result,('BV',16)): raise LinkError('seq.nth auxiliary result sort')
                return result
            return sequence[index]
        if op=='seq.extract' and len(args)==3:
            start,length=integer(args[1]),integer(args[2])
            return () if start<0 or start>=len(sequence) or length<=0 else sequence[start:start+length]
        raise LinkError('sequence arity')
    if op=='store' and len(args)==3 and isinstance(args[0],Array): return Array(args[0].default,args[0].stores+((args[1],args[2]),))
    if op=='select' and len(args)==2 and isinstance(args[0],Array): return args[0].select(args[1])
    if op in ('bv2nat','ubv_to_int','sbv_to_int') and len(args)==1 and isinstance(args[0],BV): return args[0].signed if op=='sbv_to_int' else args[0].bits
    # bv2int has conflicting historical meanings. The pinned producer emits
    # ubv_to_int/sbv_to_int; reject ambiguous dialect rather than guess.
    if op=='bv2int': raise Unsupported('ambiguous bv2int dialect')
    if op=='concat' and len(args)==2 and all(isinstance(v,BV) for v in args): return BV(args[0].width+args[1].width,(args[0].bits<<args[1].width)|args[1].bits)
    if isinstance(op,str) and op.startswith('bv'):
        if not args or not all(isinstance(v,BV) and v.width==args[0].width for v in args): raise LinkError('BV sorts')
        width=args[0].width;mask=(1<<width)-1;a=args[0];b=args[1] if len(args)==2 else None
        if op in ('bvadd','bvmul','bvand','bvor') and len(args)>2:
            result=a.bits
            for value in args[1:]:
                if op=='bvadd': result+=value.bits
                elif op=='bvmul': result*=value.bits
                elif op=='bvand': result&=value.bits
                else: result|=value.bits
                result&=mask
            return BV(width,result)
        if len(args)==1 and op in ('bvnot','bvneg'): return BV(width,(~a.bits if op=='bvnot' else -a.bits)&mask)
        if b is None: raise Unsupported('BV operation/arity: '+op)
        if op in ('bvslt','bvsle','bvsgt','bvsge','bvult','bvule','bvugt','bvuge'):
            x,y=(a.signed,b.signed) if op[2]=='s' else (a.bits,b.bits)
            return {'lt':x<y,'le':x<=y,'gt':x>y,'ge':x>=y}[op[3:]]
        if op=='bvadd': result=a.bits+b.bits
        elif op=='bvsub': result=a.bits-b.bits
        elif op=='bvmul': result=a.bits*b.bits
        elif op=='bvand': result=a.bits&b.bits
        elif op=='bvor': result=a.bits|b.bits
        elif op=='bvxor': result=a.bits^b.bits
        elif op=='bvshl': result=0 if b.bits>=width else a.bits<<b.bits
        elif op=='bvlshr': result=0 if b.bits>=width else a.bits>>b.bits
        elif op=='bvashr': result=(-1 if a.signed<0 else 0) if b.bits>=width else a.signed>>b.bits
        elif op in ('bvsdiv','bvsrem','bvudiv','bvurem'):
            if b.bits==0: raise Unsupported('zero divisor SMT totalization')
            if op in ('bvudiv','bvurem'): result=a.bits//b.bits if op=='bvudiv' else a.bits%b.bits
            else:
                quotient=abs(a.signed)//abs(b.signed)*(-1 if (a.signed<0)!=(b.signed<0) else 1)
                result=quotient if op=='bvsdiv' else a.signed-quotient*b.signed
        else: raise Unsupported('BV operation: '+op)
        return BV(width,result&mask)
    raise Unsupported('SMT operation: '+str(op))

def model(text):
    roots=expressions(text)
    if len(roots)==1 and isinstance(roots[0],list) and roots[0] and roots[0][0]=='model': roots=roots[0][1:]
    env={};sorts={}
    for n in roots:
        if not isinstance(n,list) or len(n)!=5 or n[0]!='define-fun' or not isinstance(n[1],str) or n[1] in env: raise LinkError('raw model definition')
        if n[2]!=[]:
            if n[1]!='seq.nth_u': raise Unsupported('raw model function: '+n[1])
            parameters=n[2]
            if len(parameters)!=2 or any(not isinstance(p,list) or len(p)!=2 or not isinstance(p[0],str) for p in parameters) or parameters[0][0]==parameters[1][0] or sort(parameters[0][1])!=('SEQ16',) or sort(parameters[1][1])!='Int' or sort(n[3])!=('BV',16): raise LinkError('seq.nth auxiliary signature')
            if auxiliary_sort(n[4],{p[0]:sort(p[1]) for p in parameters})!=('BV',16): raise LinkError('seq.nth auxiliary body sort')
            # Definition is interpreted only on an underspecified nth occurrence;
            # it never overrides valid sequence access or creates Java semantics.
            env[n[1]]=Function(tuple(p[0] for p in parameters),n[4]);continue
        wanted=sort(n[3]);value=evaluate(n[4],{})
        if not typed(value,wanted): raise LinkError('raw model value sort')
        env[n[1]]=value;sorts[n[1]]=wanted
    return env,sorts

def check(query, raw_model, completion=None):
    env,model_sorts=model(raw_model);declared={};assertions=[]
    for n in expressions(query):
        if not isinstance(n,list) or not n: raise LinkError('SMT statement')
        if n[0]=='declare-fun' and len(n)==4 and n[2]==[] and isinstance(n[1],str) and n[1] not in declared: declared[n[1]]=sort(n[3])
        elif n[0]=='assert' and len(n)==2: assertions.append(n[1])
        else: raise Unsupported('SMT statement: '+str(n[0]))
    if not assertions: raise LinkError('missing SMT assertions')
    if set(model_sorts)-set(declared) or any(model_sorts[k]!=declared[k] for k in model_sorts): raise LinkError('raw model declaration disagreement')
    completed=[]
    for name,wanted in declared.items():
        if name in env: continue
        if completion is None or name not in completion: raise Unsupported('model completion unavailable: '+name)
        if not typed(completion[name],wanted): raise LinkError('completion sort')
        env[name]=completion[name];completed.append(name)
    failed=[i for i,a in enumerate(assertions) if not boolean(evaluate(a,env))]
    if failed: raise LinkError('assignment violates SMT assertions: '+str(failed))
    return {'status':'ASSIGNMENT_SATISFIES_EMITTED_SMT','assertions':len(assertions),'rawVariables':len(model_sorts),'completedVariables':completed,'modelAuxiliaries':sorted(set(env)-set(declared)), 'scope':'NO_UNSAT_OR_JAVA_EQUIVALENCE_PROOF'},env
