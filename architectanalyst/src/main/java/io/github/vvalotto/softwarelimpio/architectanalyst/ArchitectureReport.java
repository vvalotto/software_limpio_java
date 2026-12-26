package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.architectanalyst.history.Measure;
import io.github.vvalotto.softwarelimpio.architectanalyst.history.Snapshot;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Resultado de una corrida.
 *
 * @param totalFiles archivos recibidos para analizar
 * @param checksRun verificaciones ejecutadas
 * @param results todo lo que se midió, primero lo más grave
 * @param failures lo que no se pudo analizar
 * @param comparedWith corrida con la que se comparan los valores
 * @param elapsed duración de la corrida
 */
public record ArchitectureReport(
        int totalFiles,
        List<String> checksRun,
        List<MetricResult> results,
        List<AnalysisFailure> failures,
        Optional<Snapshot> comparedWith,
        Duration elapsed) {

    private static final Comparator<MetricResult> READING_ORDER =
            Comparator.comparing(MetricResult::severity)
                    .reversed()
                    .thenComparing(MetricResult::module)
                    .thenComparing(MetricResult::metric);

    public ArchitectureReport {
        checksRun = List.copyOf(checksRun);
        results = results.stream().sorted(READING_ORDER).toList();
        failures = List.copyOf(failures);
    }

    /** Indica si se pudo analizar todo lo pedido. */
    public boolean isComplete() {
        return failures.isEmpty();
    }

    /** Resultados de una gravedad. */
    public List<MetricResult> withSeverity(Severity severity) {
        return results.stream().filter(result -> result.severity() == severity).toList();
    }

    /** Resultados con una tendencia. */
    public List<MetricResult> withTrend(Trend trend) {
        return results.stream()
                .filter(result -> result.trend().filter(trend::equals).isPresent())
                .toList();
    }

    /** Valores medidos, para guardarlos en el historial. */
    public Snapshot toSnapshot(String sprint, List<String> targets, LocalDateTime timestamp) {
        return new Snapshot(
                timestamp.toString(),
                sprint,
                targets,
                results.stream()
                        .filter(result -> result.value().isPresent())
                        .map(result ->
                                new Measure(
                                        result.metric(),
                                        result.module(),
                                        result.value().getAsDouble()))
                        .toList());
    }

    /** Devuelve el mismo reporte con las tendencias respecto de otra corrida. */
    public ArchitectureReport comparedWith(Snapshot previous) {
        return new ArchitectureReport(
                totalFiles,
                checksRun,
                results.stream()
                        .map(result ->
                                result.comparedWith(
                                        previous.value(result.metric(), result.module())))
                        .toList(),
                failures,
                Optional.of(previous),
                elapsed);
    }
}
