package io.github.vvalotto.softwarelimpio.designreviewer.bytecode;

import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Encuentra las clases compiladas de un proyecto Maven o Gradle. */
final class CompiledClasses {

    private static final Path SOURCES = Path.of("src", "main", "java");
    private static final List<Path> OUTPUTS =
            List.of(Path.of("target", "classes"), Path.of("build", "classes", "java", "main"));

    private CompiledClasses() {}

    /**
     * Carpetas con las clases de todos los tipos.
     *
     * @throws IllegalStateException si falta compilar alguno o cambió después de compilarlo
     */
    static Set<Path> foldersOf(List<TypeModel> types) {
        Set<Path> folders = new LinkedHashSet<>();
        for (TypeModel type : types) {
            Path folder =
                    outputFolder(type)
                            .filter(output -> isUpToDate(type, output))
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            ("No hay una versión compilada y al día de '%s'."
                                                 + " Compilá el proyecto, o desactivá esta"
                                                 + " verificación")
                                                    .formatted(type.simpleName())));
            folders.add(folder);
        }
        return folders;
    }

    private static Optional<Path> outputFolder(TypeModel type) {
        Path folder = type.file().toAbsolutePath().normalize().getParent();
        while (folder != null && !folder.endsWith(SOURCES)) {
            folder = folder.getParent();
        }
        return Optional.ofNullable(folder)
                .map(sources -> sources.getParent().getParent().getParent())
                .flatMap(module ->
                        OUTPUTS.stream()
                                .map(module::resolve)
                                .filter(Files::isDirectory)
                                .findFirst());
    }

    private static boolean isUpToDate(TypeModel type, Path output) {
        Path compiled = output.resolve(type.name().replace('.', '/') + ".class");
        try {
            return Files.isRegularFile(compiled)
                    && Files.getLastModifiedTime(compiled)
                                    .compareTo(Files.getLastModifiedTime(type.file()))
                            >= 0;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
