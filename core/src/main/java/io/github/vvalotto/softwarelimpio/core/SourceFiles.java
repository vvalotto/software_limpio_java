package io.github.vvalotto.softwarelimpio.core;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

/** Busca los archivos Java a analizar. */
public final class SourceFiles {

    private SourceFiles() {}

    /**
     * Devuelve los archivos {@code .java} de los destinos, sin repetidos y ordenados.
     *
     * <p>Cada patrón de exclusión se compara con cualquier tramo de la ruta relativa al destino:
     * {@code target} excluye esa carpeta a cualquier profundidad y {@code src/test}, ese par. Si el
     * destino es un archivo, se compara la ruta tal como se recibió.
     *
     * <p>{@code module-info.java} no se devuelve: no tiene tipos y PMD no entiende todas sus
     * formas.
     */
    public static List<Path> collect(Collection<Path> targets, Collection<String> excludePatterns)
            throws IOException {
        List<PathMatcher> excluded =
                excludePatterns.stream()
                        .map(pattern ->
                                FileSystems.getDefault()
                                        .getPathMatcher(
                                                "glob:{" + pattern + ",**/" + pattern + "}"))
                        .toList();
        Set<Path> files = new TreeSet<>();
        for (Path target : targets) {
            Files.walkFileTree(
                    target,
                    new SimpleFileVisitor<>() {
                        @Override
                        public FileVisitResult preVisitDirectory(
                                Path dir, BasicFileAttributes attributes) {
                            return isExcluded(dir)
                                    ? FileVisitResult.SKIP_SUBTREE
                                    : FileVisitResult.CONTINUE;
                        }

                        @Override
                        public FileVisitResult visitFile(
                                Path file, BasicFileAttributes attributes) {
                            if (isSource(file) && !isExcluded(file)) {
                                files.add(file.normalize());
                            }
                            return FileVisitResult.CONTINUE;
                        }

                        private boolean isExcluded(Path path) {
                            if (path.equals(target)) {
                                return isGivenFileExcluded(target, excluded);
                            }
                            return matches(target.relativize(path), excluded);
                        }
                    });
        }
        return List.copyOf(files);
    }

    private static boolean isSource(Path file) {
        String name = file.getFileName().toString();
        return name.endsWith(".java") && !name.equals("module-info.java");
    }

    /** Un archivo recibido como destino no pasa por sus carpetas, así que se revisan acá. */
    private static boolean isGivenFileExcluded(Path target, List<PathMatcher> excluded) {
        if (!Files.isRegularFile(target)) {
            return false;
        }
        Path path = target.isAbsolute() ? target.getFileName() : target.normalize();
        return IntStream.rangeClosed(1, path.getNameCount())
                .anyMatch(length -> matches(path.subpath(0, length), excluded));
    }

    private static boolean matches(Path path, List<PathMatcher> excluded) {
        return excluded.stream().anyMatch(matcher -> matcher.matches(path));
    }
}
