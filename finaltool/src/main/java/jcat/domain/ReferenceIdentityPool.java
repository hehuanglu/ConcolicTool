package jcat.domain;

import java.util.*;
import jcat.domain.PrimitiveIr.*;
import jcat.domain.SolverContract.*;

/** Input identities and allowed-ID constraints; no object content lives here. */
public final class ReferenceIdentityPool {
    private final SortedMap<Integer,String> slots=new TreeMap<>();
    private final Map<ObjectId,Integer> arraySlots=new HashMap<>();
    private final String methodId;
    public ReferenceIdentityPool(Method method) {
        methodId=method.id;int id=1;
        Map<String,Integer> childSlots=new TreeMap<>();
        for(Parameter parameter:method.parameters)if(parameter.valueType.reference()) {
            String type=parameter.valueType.keyword;
            if(type.equals("java.lang.Object"))
                throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_PARAMETER: "+type);
            addSlot(id++,type);
            while(ValueGraph.nestedArray(type)) {
                type=ValueGraph.arrayComponent(type);
                childSlots.merge(type,ExecutionBounds.INPUT_CONTAINER,Integer::sum);
            }
        }
        for(Map.Entry<String,Integer> children:childSlots.entrySet())
            for(int i=0;i<children.getValue();i++)addSlot(id++,children.getKey());
    }
    private void addSlot(int slot,String type) {
        slots.put(slot,type);
        if(type.endsWith("[]"))arraySlots.put(objectId(type,slot),slot);
    }
    int arraySlot(ObjectId id) {
        Integer slot=arraySlots.get(id);
        if(slot==null)throw new IllegalStateException("ARRAY_HEAP_MISSING: "+id);
        return slot;
    }
    private static ObjectId objectId(String type,int slot) {
        return new ObjectId(ObjectId.kindOf(type),"pool:"+slot);
    }
    public SortedMap<Integer,String> slots(){return Collections.unmodifiableSortedMap(slots);}
    public String symbol(int slot,String role){return methodId+"/reference-pool/"+slot+"/"+role;}
    public RefValue resolve(String type,long selected) {
        if(selected==0)return RefValue.nil(type);
        if(selected<0 || selected>Integer.MAX_VALUE || !type.equals(slots.get((int)selected)))
            throw new IllegalArgumentException("REFERENCE_ID_TYPE");
        return RefValue.of(type,objectId(type,(int)selected));
    }
    Term allowed(Term reference,String type) {
        Term allowed=ReferenceInputs.eq(reference,Terms.literal(Sort.INT32,0));
        for(Map.Entry<Integer,String> slot:slots.entrySet())if(slot.getValue().equals(type))
            allowed=Terms.op("|",Sort.BOOL,allowed,ReferenceInputs.eq(reference,Terms.literal(Sort.INT32,slot.getKey())));
        return allowed;
    }
    public List<Term> constraints(Method method) {
        List<Term> terms=new ArrayList<>();
        for(Parameter p:method.parameters) {
            if(!p.valueType.reference()){terms.addAll(p.javaType.inputConstraints(p.id));continue;}
            terms.add(allowed(Terms.variable(Sort.INT32,p.id),p.valueType.keyword));
        }
        return terms;
    }
}
