package io.github.vvalotto.softwarelimpio.core;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Algo que no se pudo analizar. No es un hallazgo: significa que el resultado está incompleto.
 *
 * @param source herramienta que falló
 * @param file archivo afectado, o vacío si falló la herramienta entera
 * @param message motivo
 */
public record AnalysisFailure(String source, Optional<Path> file, String message) {

    public AnalysisFailure {
        Objects.requireNonNull(source);
        Objects.requireNonNull(file);
        Objects.requireNonNull(message);
    }

    /** Devuelve la misma falla con otra forma de escribir la ruta. */
    public AnalysisFailure withFile(Optional<Path> newFile) {
        return new AnalysisFailure(source, newFile, message);
    }
}
