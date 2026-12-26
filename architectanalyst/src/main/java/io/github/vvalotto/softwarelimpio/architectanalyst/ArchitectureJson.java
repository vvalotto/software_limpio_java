package io.github.vvalotto.softwarelimpio.architectanalyst;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import io.github.vvalotto.softwarelimpio.architectanalyst.history.Snapshot;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * Reporte JSON con la misma estructura que la versión Python.
 *
 * <p>Agrega {@code summary.complete}, {@code summary.compared_with}, {@code previous_value} en cada
 * resultado y {@code failures}. La tendencia puede ser además {@code changed}, y el símbolo indica
 * si el valor subió o bajó, no si mejoró.
 */
final class ArchitectureJson {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private ArchitectureJson() {}

    static String render(ArchitectureReport report, String sprint, LocalDateTime timestamp) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("summary", summary(report, sprint, timestamp));
        root.put("results", toMaps(report.results()));
        root.put("failures", report.failures().stream().map(ArchitectureJson::toMap).toList());
        Map<String, Object> bySeverity = new LinkedHashMap<>();
        for (Severity severity : List.of(Severity.CRITICAL, Severity.WARNING, Severity.INFO)) {
            bySeverity.put(severity.label(), toMaps(report.withSeverity(severity)));
        }
        root.put("by_severity", bySeverity);
        try {
            return MAPPER.writeValueAsString(root) + System.lineSeparator();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo generar el JSON", e);
        }
    }

    private static Map<String, Object> summary(
            ArchitectureReport report, String sprint, LocalDateTime timestamp) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("sprint_id", sprint);
        summary.put("total_files", report.totalFiles());
        summary.put("metrics_executed", report.checksRun().size());
        summary.put("elapsed_seconds", Math.round(report.elapsed().toMillis() / 10.0) / 100.0);
        summary.put("timestamp", timestamp.toString());
        summary.put("complete", report.isComplete());
        summary.put("total_results", report.results().size());
        summary.put("critical_violations", report.withSeverity(Severity.CRITICAL).size());
        summary.put("warnings", report.withSeverity(Severity.WARNING).size());
        summary.put("infos", report.withSeverity(Severity.INFO).size());
        summary.put("trend_available", report.comparedWith().isPresent());
        summary.put("compared_with", report.comparedWith().map(Snapshot::title).orElse(null));
        summary.put("should_block", false);
        return summary;
    }

    private static List<Map<String, Object>> toMaps(List<MetricResult> results) {
        return results.stream().map(ArchitectureJson::toMap).toList();
    }

    private static Map<String, Object> toMap(MetricResult result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("analyzer", result.check());
        map.put("metric", result.metric());
        map.put("severity", result.severity().label());
        map.put("message", result.message());
        map.put("module", result.module());
        map.put("value", orNull(result.value()));
        map.put("threshold", orNull(result.threshold()));
        map.put("previous_value", orNull(result.previous()));
        map.put("trend", result.trend().map(Trend::label).orElse(null));
        map.put("trend_symbol", symbol(result));
        return map;
    }

    private static String symbol(MetricResult result) {
        if (result.trend().isEmpty()) {
            return "—";
        }
        int change = Double.compare(result.value().getAsDouble(), result.previous().getAsDouble());
        return change == 0 ? "=" : change > 0 ? "↑" : "↓";
    }

    private static Double orNull(OptionalDouble value) {
        return value.isPresent() ? value.getAsDouble() : null;
    }

    private static Map<String, Object> toMap(AnalysisFailure failure) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("source", failure.source());
        map.put("file", failure.file().map(Path::toString).orElse(null));
        map.put("message", failure.message());
        return map;
    }
}
