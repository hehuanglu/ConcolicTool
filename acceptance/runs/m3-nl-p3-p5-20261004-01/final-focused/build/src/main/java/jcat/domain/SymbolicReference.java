package jcat.domain;

import jcat.domain.SolverContract.*;
import java.util.*;

/** Concrete content with solver-neutral terms; null is an explicit absent node. */
public final class SymbolicReference {
    public final String id,type;
    public final ValueGraph.Node node;
    public final Term length;
    public final List<Term> elements,nullElements;
    public final boolean identitySupported;
    public final BoxedRecord boxedRecord;
    public final Term arrayContent;
    public final RefValue refValue;
    public final StringTerm stringContent;
    public final ArrayTerm typedArrayContent;
    public SymbolicReference(String id,String type,ValueGraph.Node node,Term length,List<Term> elements,List<Term> nullElements,boolean identitySupported) {
        this(id,type,node,length,elements,nullElements,identitySupported,null);
    }
    public SymbolicReference(String id,String type,ValueGraph.Node node,Term length,List<Term> elements,List<Term> nullElements,boolean identitySupported,Term arrayContent) {
        this.id=id;this.type=type;this.node=node;this.length=length;this.elements=List.copyOf(elements);
        this.nullElements=List.copyOf(nullElements);this.identitySupported=identitySupported;
        boxedRecord=null;this.arrayContent=arrayContent;
        refValue=node==null?RefValue.nil(type):RefValue.of(type,new ObjectId(ObjectId.kindOf(type),id));
        stringContent=null;
        typedArrayContent=arrayContent==null?null:ArrayTerm.of(ValueGraph.primitive(type.substring(0,type.length()-2)),arrayContent);
    }
    public SymbolicReference(RefValue reference,ValueGraph.Node node,StringTerm string,ArrayTerm array,
                             Term length,boolean identitySupported) {
        this.refValue=Objects.requireNonNull(reference);this.id=reference.isNull()?"":reference.objectId.key;
        this.type=reference.declaredType;this.node=node;this.length=length;
        this.stringContent=string;this.typedArrayContent=array;this.arrayContent=array==null?null:array.term;
        this.elements=List.of();this.nullElements=List.of();this.identitySupported=identitySupported;
        this.boxedRecord=null;
        if(reference.isNull()!=(node==null))throw new IllegalArgumentException("REFERENCE_CONTENT_MISMATCH");
        if(node!=null && !node.type.equals(type))throw new IllegalArgumentException("REFERENCE_NODE_TYPE");
    }
    public SymbolicReference(RefValue reference,ValueGraph.Node node,BoxedRecord payload,boolean identitySupported) {
        refValue=Objects.requireNonNull(reference);id=reference.isNull()?"":reference.objectId.key;
        type=reference.declaredType;this.node=node;this.boxedRecord=payload;
        if(!BoxedRecord.supported(type) || reference.isNull()!=(node==null) || node!=null && !node.type.equals(type) ||
                payload==null || !payload.type.equals(type))throw new IllegalArgumentException("BOXED_REFERENCE_RECORD");
        length=null;elements=List.of();nullElements=List.of();this.identitySupported=identitySupported;
        arrayContent=null;stringContent=null;typedArrayContent=null;
    }
    public Term at(Term index) {
        if(stringContent!=null)return stringContent.charAt(index);
        if(typedArrayContent!=null)return typedArrayContent.select(index);
        if(arrayContent!=null)return Terms.op("array-select",Sort.INT32,arrayContent,index);
        Term result=Terms.literal(elements.isEmpty()?Sort.INT32:elements.get(0).sort,0);
        for(int i=elements.size()-1;i>=0;i--)result=ReferenceInputs.ite(ReferenceInputs.eq(index,Terms.literal(Sort.INT32,i)),elements.get(i),result);
        return result;
    }
    public Term nilAt(Term index) {
        Term result=Terms.literal(Sort.BOOL,0);
        for(int i=nullElements.size()-1;i>=0;i--)result=ReferenceInputs.ite(ReferenceInputs.eq(index,Terms.literal(Sort.INT32,i)),nullElements.get(i),result);
        return result;
    }
}
