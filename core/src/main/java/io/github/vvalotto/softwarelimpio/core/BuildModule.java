package io.github.vvalotto.softwarelimpio.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Módulo Maven o Gradle con la estructura de carpetas habitual.
 *
 * @param root carpeta del módulo
 */
public record BuildModule(Path root) {

    private static final Path SOURCES = Path.of("src", "main", "java");
    private static final List<Path> CLASSES =
            List.of(Path.of("target", "classes"), Path.of("build", "classes", "java", "main"));

    /** Módulo al que pertenece un archivo fuente; vacío si no está en {@code src/main/java}. */
    public static Optional<BuildModule> of(Path source) {
        Path folder = source.toAbsolutePath().normalize().getParent();
        while (folder != null && !folder.endsWith(SOURCES)) {
            folder = folder.getParent();
        }
        return Optional.ofNullable(folder)
                .map(sources -> new BuildModule(sources.getParent().getParent().getParent()));
    }

    /** Carpeta con las clases compiladas, si existe. */
    public Optional<Path> classes() {
        return CLASSES.stream().map(root::resolve).filter(Files::isDirectory).findFirst();
    }

    /** Ruta de un archivo fuente a partir de la carpeta de fuentes. */
    public Path relativize(Path source) {
        return root.resolve(SOURCES).relativize(source.toAbsolutePath().normalize());
    }
}
