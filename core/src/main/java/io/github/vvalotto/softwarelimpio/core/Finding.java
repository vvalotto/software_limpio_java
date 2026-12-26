package io.github.vvalotto.softwarelimpio.core;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;

/**
 * Un problema encontrado en el código analizado.
 *
 * @param check identificador de la verificación que lo encontró
 * @param severity gravedad
 * @param message descripción para quien lee el reporte
 * @param file archivo afectado
 * @param line línea, contando desde 1
 * @param details datos propios del agente que lo encontró, para el reporte JSON
 */
public record Finding(
        String check,
        Severity severity,
        String message,
        Path file,
        int line,
        Map<String, Object> details) {

    /** Orden de lectura: por archivo, línea y verificación. */
    public static final Comparator<Finding> READING_ORDER =
            Comparator.comparing(Finding::file)
                    .thenComparingInt(Finding::line)
                    .thenComparing(Finding::check)
                    .thenComparing(Finding::message);

    public Finding {
        Objects.requireNonNull(check);
        Objects.requireNonNull(severity);
        Objects.requireNonNull(message);
        Objects.requireNonNull(file);
        details = Map.copyOf(details);
    }

    /** Crea un hallazgo sin datos adicionales. */
    public Finding(String check, Severity severity, String message, Path file, int line) {
        this(check, severity, message, file, line, Map.of());
    }

    /** Devuelve el mismo hallazgo con otra forma de escribir la ruta. */
    public Finding withFile(Path newFile) {
        return new Finding(check, severity, message, newFile, line, details);
    }
}
