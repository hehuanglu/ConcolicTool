package jcat.frontend;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Explicit resolved build inputs; no automatic execution of Maven or processors. */
public final class ProjectEnvironment {
    public final Path projectRoot;
    public final List<Path> sourceRoots, classpath;
    public final int release = 11;
    public final String encoding = "UTF-8";
    public ProjectEnvironment(Path projectRoot, List<Path> sourceRoots, List<Path> classpath) throws IOException {
        this.projectRoot = projectRoot.toRealPath();
        if (sourceRoots.isEmpty()) throw new IllegalArgumentException("No source roots");
        List<Path> roots = new ArrayList<>();
        for (Path root : sourceRoots) {
            Path resolved = root.toRealPath();
            if (!resolved.startsWith(this.projectRoot) || !Files.isDirectory(resolved))
                throw new IllegalArgumentException("Source root outside project");
            for (Path previous : roots)
                if (resolved.startsWith(previous) || previous.startsWith(resolved))
                    throw new IllegalArgumentException("Overlapping source roots");
            roots.add(resolved);
        }
        this.sourceRoots = List.copyOf(roots);
        List<Path> jars = new ArrayList<>();
        for (Path jar : classpath) {
            Path real = jar.toRealPath();
            if (!Files.isRegularFile(real) || !real.toString().endsWith(".jar"))
                throw new IllegalArgumentException("M1 classpath requires pinned jar files");
            jars.add(real);
        }
        this.classpath = List.copyOf(jars);
    }
}
