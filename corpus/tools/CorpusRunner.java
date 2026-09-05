package corpus.tools;

import core.testGeneration.TestGeneration;
import core.testGeneration.ConcolicTestGeneration.ConcolicTestingWithStub.ConcolicTestingWithStub4Libs;
import core.z3.Z3NativeLoader;

public final class CorpusRunner {
    private CorpusRunner() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            throw new IllegalArgumentException("usage: CorpusRunner <source-file> <method> <class-file-name>");
        }
        Z3NativeLoader.load();
        Object result = ConcolicTestingWithStub4Libs.runFullConcolic(
                1, args[0], args[1], args[2], TestGeneration.Coverage.BRANCH);
        System.out.println("CORPUS_RESULT=" + result);
    }
}
