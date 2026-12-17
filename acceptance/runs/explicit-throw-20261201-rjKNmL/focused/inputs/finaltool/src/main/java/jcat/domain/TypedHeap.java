package jcat.domain;

import java.util.*;

/** Path-local typed records keyed only by object identity. */
public final class TypedHeap {
    public static final class Record {
        public final ObjectId id;
        public final ValueGraph.Node concrete;
        public final StringTerm string;
        public final ArrayTerm array;
        public final BoxedRecord boxed;
        public final long version;
        public final String provenance;
        public Record(ObjectId id,ValueGraph.Node concrete,StringTerm string,ArrayTerm array,long version,String provenance) {
            this(id,concrete,string,array,null,version,provenance);
        }
        public Record(ObjectId id,ValueGraph.Node concrete,StringTerm string,ArrayTerm array,BoxedRecord boxed,long version,String provenance) {
            this.boxed=boxed;
            if(id.kind==ObjectId.Kind.BOXED && (boxed==null || !boxed.type.equals(concrete.type)))throw new IllegalArgumentException("HEAP_BOXED_CONTENT");
            this.id=Objects.requireNonNull(id);this.concrete=Objects.requireNonNull(concrete);
            if(id.kind!=ObjectId.kindOf(concrete.type))throw new IllegalArgumentException("HEAP_RECORD_KIND");
            if(id.kind==ObjectId.Kind.STRING && (string==null || array!=null))throw new IllegalArgumentException("HEAP_STRING_CONTENT");
            if(id.kind==ObjectId.Kind.ARRAY && (array==null || string!=null ||
                    !ValueGraph.arrayComponent(concrete.type).equals(array.component)))throw new IllegalArgumentException("HEAP_ARRAY_CONTENT");
            if(version<0)throw new IllegalArgumentException("HEAP_VERSION");
            this.string=string;this.array=array;this.version=version;this.provenance=Objects.requireNonNull(provenance);
        }
    }
    private final Map<ObjectId,Record> records;
    public TypedHeap(){records=Map.of();}
    private TypedHeap(Map<ObjectId,Record> records){this.records=Map.copyOf(records);}
    public Record get(ObjectId id) {
        Record record=records.get(id);
        if(record==null)throw new IllegalArgumentException("DANGLING_HEAP_REFERENCE: "+id);
        return record;
    }
    public TypedHeap put(Record record) {
        Map<ObjectId,Record> next=new HashMap<>(records);
        Record previous=next.get(record.id);
        if(previous!=null && record.version!=previous.version+1 && record!=previous)
            throw new IllegalArgumentException("HEAP_VERSION_SEQUENCE");
        next.put(record.id,record);return new TypedHeap(next);
    }
    public Collection<Record> records(){return records.values();}
}
