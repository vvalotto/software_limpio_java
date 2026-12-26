package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.Severity;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Resultado de medir algo del proyecto.
 *
 * @param check identificador de la verificación
 * @param metric nombre de la métrica
 * @param module paquete, clase o proyecto medido
 * @param value valor, o vacío si no se pudo medir
 * @param threshold límite, o vacío si la métrica solo informa
 * @param direction qué significa que el valor suba
 * @param severity gravedad; {@code INFO} si no supera ningún límite
 * @param message descripción para quien lee el reporte
 * @param previous valor en la corrida con la que se compara
 */
public record MetricResult(
        String check,
        String metric,
        String module,
        OptionalDouble value,
        OptionalDouble threshold,
        Direction direction,
        Severity severity,
        String message,
        OptionalDouble previous) {

    /** Módulo de los resultados que son de todo el proyecto. */
    public static final String PROJECT = "(proyecto)";

    /** Devuelve el mismo resultado con el valor anterior. */
    public MetricResult comparedWith(OptionalDouble previousValue) {
        return new MetricResult(
                check,
                metric,
                module,
                value,
                threshold,
                direction,
                severity,
                message,
                previousValue);
    }

    /** Tendencia; vacía si falta alguno de los dos valores. */
    public Optional<Trend> trend() {
        return value.isPresent() && previous.isPresent()
                ? Optional.of(Trend.between(previous.getAsDouble(), value.getAsDouble(), direction))
                : Optional.empty();
    }
}
