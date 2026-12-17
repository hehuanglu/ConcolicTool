package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;

/** Input identities and allowed-ID constraints; no object content lives here. */
public final class ReferenceIdentityPool {
    private final SortedMap<Integer,String> slots=new TreeMap<>();
    private final String methodId;
    public ReferenceIdentityPool(Method method) {
        methodId=method.id;int id=1;
        for(Parameter parameter:method.parameters)if(parameter.valueType.reference()) {
            String type=parameter.valueType.keyword;
            if(type.equals("java.lang.Object"))
                throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_PARAMETER: "+type);
            slots.put(id++,type);
        }
    }
    public SortedMap<Integer,String> slots(){return Collections.unmodifiableSortedMap(slots);}
    public String symbol(int slot,String role){return methodId+"/reference-pool/"+slot+"/"+role;}
    public RefValue resolve(String type,long selected) {
        if(selected==0)return RefValue.nil(type);
        if(selected<0 || selected>Integer.MAX_VALUE || !type.equals(slots.get((int)selected)))
            throw new IllegalArgumentException("REFERENCE_ID_TYPE");
        return RefValue.of(type,new ObjectId(ObjectId.kindOf(type),"pool:"+selected));
    }
    public List<Term> constraints(Method method) {
        List<Term> terms=new ArrayList<>();
        for(Parameter p:method.parameters) {
            if(!p.valueType.reference()){terms.addAll(p.javaType.inputConstraints(p.id));continue;}
            Term ref=Terms.variable(Sort.INT32,p.id),allowed=ReferenceInputs.eq(ref,Terms.literal(Sort.INT32,0));
            for(Map.Entry<Integer,String> slot:slots.entrySet())if(slot.getValue().equals(p.valueType.keyword))
                allowed=Terms.op("|",Sort.BOOL,allowed,ReferenceInputs.eq(ref,Terms.literal(Sort.INT32,slot.getKey())));
            terms.add(allowed);
        }
        return terms;
    }
}
