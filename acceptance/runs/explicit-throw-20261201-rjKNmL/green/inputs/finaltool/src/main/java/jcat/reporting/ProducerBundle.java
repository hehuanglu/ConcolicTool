package jcat.reporting;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.stream.Collectors;

/** Producer-owned provenance, separate from Java semantic certification. */
public final class ProducerBundle {
    private final Path output;
    private final String runId;
    public ProducerBundle(Path output,String method,String coverage,int maxPaths,Path nativeDirectory) throws IOException {
        this(output,method,coverage,maxPaths,nativeDirectory,UUID.randomUUID().toString());
    }
    public ProducerBundle(Path output,String method,String coverage,int maxPaths,Path nativeDirectory,String runId) throws IOException {
        this(output,method,coverage,maxPaths,nativeDirectory,runId,jcat.domain.exploration.ExplorationAlgorithms.PREFIX_NEGATION);
    }
    public ProducerBundle(Path output,String method,String coverage,int maxPaths,Path nativeDirectory,String runId,String algorithmId) throws IOException {
        this.runId=Objects.requireNonNull(runId);
        this.output=output;
        Map<String,Object> config=new TreeMap<>(Map.of("schemaVersion",1,"method",method,"javaRelease",11,"coverage",coverage,
            "loopBound",3,"maxPaths",maxPaths,"queryMillis",5000,"jobMillis",120000,"seed",0));
        config.put("budgetPolicy","EXPLORATION_120S_REPLAY_60S_V1");config.put("replayMillis",60000);
        config.put("graphValidationVersion",2);config.put("executionBoundsArtifact","producer-execution-bounds.json");config.put("callDepthBound",3);config.put("stringUtf16Bound",16);config.put("containerBound",8);config.put("replayObservationSchema",3);
        Map<String,Object> algorithm=jcat.domain.exploration.ExplorationAlgorithms.describe(algorithmId);
        write("producer-exploration.json",algorithm);
        config.put("explorationSchemaVersion",1);config.put("explorationAlgorithm",algorithmId);
        config.put("algorithmRevision",algorithm.get("algorithmRevision"));
        config.put("explorationArtifact","producer-exploration.json");config.put("explorationPolicySha256",sha(output.resolve("producer-exploration.json")));
        if(algorithmId.equals(jcat.domain.exploration.ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED))
            Files.writeString(output.resolve("directed-events.jsonl"),"",StandardOpenOption.CREATE_NEW);
        Files.writeString(output.resolve("exploration-telemetry.jsonl"),"",StandardOpenOption.CREATE_NEW);
        write("producer-config.json",config);
        Map<String,Object> tools=new TreeMap<>();
        tools.put("javaVersion",System.getProperty("java.version"));
        tools.put("platform",System.getProperty("os.name")+"/"+System.getProperty("os.arch"));
        Map<String,String> binaries=new TreeMap<>();
        for(String name:List.of("java","javac")) {
            Path binary=Paths.get(System.getProperty("java.home"),"bin",name).toRealPath();
            binaries.put(binary.toString(),sha(binary));
        }
        tools.put("jdkBinaries",binaries);
        Map<String,Object> classpath=new TreeMap<>();
        for(String entry:System.getProperty("java.class.path").split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            Path path=Paths.get(entry).toRealPath();
            classpath.put(path.toString(),Files.isDirectory(path)?inventory(path):Map.of("sha256",sha(path)));
        }
        for(Class<?> type:List.of(ProducerBundle.class,jcat.frontend.JdtFrontend.class,jcat.solver.Z3Solver.class)) {
            try {
                Path path=Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
                classpath.put(path.toString(),Files.isDirectory(path)?inventory(path):Map.of("sha256",sha(path)));
            } catch(java.net.URISyntaxException failure) {throw new IOException("PRODUCER_CODE_SOURCE",failure);}
        }
        tools.put("classpath",classpath);
        Map<String,String> nativeHashes=new TreeMap<>();
        for(String stem:List.of("libz3","libz3java")) {
            Path path=nativeDirectory.resolve(stem+(System.getProperty("os.name").contains("Mac")?".dylib":".so"));
            if(Files.isRegularFile(path))nativeHashes.put(path.toRealPath().toString(),sha(path));
        }
        tools.put("native",nativeHashes);tools.put("nativeStatus",nativeHashes.size()==2?"HASHED":"NOT_PRODUCED");
        tools.put("schemaVersion",1);
        write("producer-toolchain.json",tools);
        write("producer-oracle.json",Map.of("schemaVersion",1,"policy","ORIGINAL_JAVA_AND_INDEPENDENT_CONTROL_REPLAY",
            "expectedValues","MODEL_OUTCOME_REPLAY_ASSERTIONS","independentGoldenReview","NOT_ATTACHED",
            "semanticCertification","NOT_CLAIMED","replayObservationSchema",2,"inputPolicy","IMMUTABLE_PRE_INPUT","postStatePolicy","TYPED_CONTENT_NULL_AND_SUPPORTED_ALIAS"));
    }
    public void seal(String stageReport) throws IOException {
        Map<String,String> source=Files.isDirectory(output.resolve("snapshot"))?inventory(output.resolve("snapshot")):Map.of();
        write("producer-source.json",Map.of("schemaVersion",1,"root","snapshot","files",source,
            "status",source.isEmpty()?"NOT_PRODUCED":"HASHED"));
        Map<String,String> semantic=new TreeMap<>();
        for(Map.Entry<String,String> item:inventory(output).entrySet())
            if(semantic(item.getKey()))semantic.put(item.getKey(),item.getValue());
        write("producer-semantic.json",Map.of("schemaVersion",1,"files",semantic,
            "scope","M2_SEMANTIC_ARTIFACT_BYTES_WITHOUT_PROCESS_TELEMETRY"));
        Map<String,Object> artifacts=new TreeMap<>();
        for(Map.Entry<String,String> item:inventory(output).entrySet())
            artifacts.put(item.getKey(),Map.of("path",item.getKey(),"sha256",item.getValue(),"runId",runId));
        String manifest="{\"schema\":\"jcat-m2-producer-bundle\",\"schemaVersion\":2,\"runId\":"+json(runId)
            +",\"artifacts\":"+json(artifacts)+",\"stageReport\":"+stageReport.trim()+"}\n";
        Files.writeString(output.resolve("producer-bundle.json"),manifest,StandardOpenOption.CREATE_NEW);
    }
    public static boolean semantic(String name) {
        if(name.equals("producer-exploration.json") || name.equals("directed-events.jsonl") || name.equals("directed-goals.json"))return true;
        if(name.equals("producer-execution-bounds.json") || name.equals("prefix-input-graph.json") || name.equals("producer-config.json") || name.equals("producer-oracle.json") || name.equals("producer-source.json")
                || name.equals("run-status-canonical.json")
                || name.equals("exploration-receipt.txt") || name.equals("system-receipt.txt")
                || name.equals("prefix-replay.json"))return true;
        if(name.startsWith("snapshot/") || name.startsWith("instrumented-source/"))return name.endsWith(".java") || name.endsWith("branch-sites.txt");
        if(name.equals("structured-ir.txt") || name.equals("queries.txt") || name.equals("result.txt") || name.equals("method.txt")
                || name.startsWith("cfg-") || name.equals("coverage-config.txt") || name.equals("mcdc-witnesses.txt"))return true;
        if(name.startsWith("query-"))return name.endsWith("constraints.smt2") || name.endsWith("constraints-requested.txt")
            || name.endsWith("model.txt") || name.endsWith("status.txt");
        if(name.startsWith("input-") || name.startsWith("bounded-")) {
            String file=name.substring(name.lastIndexOf('/')+1);
            return Set.of("values.txt","typed-values.jsonl","pre-input-graph.json","expected-post-graph.json","replay-contract.json","pre-input-contract.json","actual-pre-state.json","actual-post-state.json","post-state-verdict.txt","model-trace.txt","cfg-edge-trace.txt","bound.txt","bound-details.json","JcatReplay.java",
                "branch-trace.txt","expected-control-trace.txt","selected-control-sites.txt","trace-verdict.txt",
                "arithmetic-trace.txt","expected-arithmetic-trace.txt","selected-arithmetic-sites.txt",
                "arithmetic-evaluations.txt","control-evaluations.txt","boolean-value-trace.txt","expected-boolean-value-trace.txt",
                "selected-boolean-value-sites.txt","evaluation-trace.txt","expected-evaluation-trace.txt","evaluation-ordinals.txt").contains(file);
        }
        return false;
    }
    private void write(String name,Object value) throws IOException {
        Files.writeString(output.resolve(name),json(value)+"\n",StandardOpenOption.CREATE_NEW);
    }
    private static Map<String,String> inventory(Path root) throws IOException {
        Map<String,String> files=new TreeMap<>();
        try(java.util.stream.Stream<Path> walk=Files.walk(root)) {
            for(Path path:walk.sorted().collect(Collectors.toList())) {
                if(Files.isSymbolicLink(path))throw new IOException("PRODUCER_SYMLINK_ARTIFACT");
                if(Files.isRegularFile(path))files.put(root.relativize(path).toString().replace(File.separatorChar,'/'),sha(path));
            }
        }
        return files;
    }
    private static String sha(Path path) throws IOException {
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(InputStream input=Files.newInputStream(path)) {
                byte[] buffer=new byte[65536];int length;
                while((length=input.read(buffer))>=0)digest.update(buffer,0,length);
            }
            StringBuilder result=new StringBuilder();for(byte b:digest.digest())result.append(String.format(Locale.ROOT,"%02x",b&255));
            return result.toString();
        } catch(NoSuchAlgorithmException failure) {throw new IllegalStateException(failure);}
    }
    private static String json(Object value) {
        if(value instanceof Map) {
            List<String> fields=new ArrayList<>();
            for(Object item:((Map<?,?>)value).entrySet()) {
                Map.Entry<?,?> field=(Map.Entry<?,?>)item;fields.add(json(field.getKey().toString())+":"+json(field.getValue()));
            }
            Collections.sort(fields);return "{"+String.join(",",fields)+"}";
        }
        if(value instanceof Number || value instanceof Boolean)return value.toString();
        StringBuilder result=new StringBuilder("\"");
        for(char c:value.toString().toCharArray()) {
            if(c=='"' || c=='\\')result.append('\\').append(c);
            else if(c<32)result.append(String.format(Locale.ROOT,"\\u%04x",(int)c));
            else result.append(c);
        }
        return result.append('"').toString();
    }
}
