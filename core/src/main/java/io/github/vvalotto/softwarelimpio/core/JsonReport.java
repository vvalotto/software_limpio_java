package io.github.vvalotto.softwarelimpio.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Reporte JSON con la misma estructura que la versión Python.
 *
 * <p>Agrega tres datos que allí no existen: {@code summary.complete}, {@code summary.known_issues}
 * y {@code failures}.
 */
public final class JsonReport {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private JsonReport() {}

    /** Convierte el reporte a JSON. */
    public static String render(AnalysisReport report, LocalDateTime timestamp) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("summary", summary(report, timestamp));
        root.put("results", toMaps(report.findings()));
        root.put("failures", report.failures().stream().map(JsonReport::toMap).toList());
        if (!report.findings().isEmpty()) {
            Map<String, Object> bySeverity = new LinkedHashMap<>();
            bySeverity.put("errors", toMaps(report.withSeverity(Severity.ERROR)));
            bySeverity.put("warnings", toMaps(report.withSeverity(Severity.WARNING)));
            bySeverity.put("infos", toMaps(report.withSeverity(Severity.INFO)));
            root.put("by_severity", bySeverity);
            root.put(
                    "by_module",
                    report.findings().stream()
                            .collect(
                                    Collectors.groupingBy(
                                            JsonReport::moduleName,
                                            TreeMap::new,
                                            Collectors.mapping(
                                                    JsonReport::toMap, Collectors.toList()))));
        }
        try {
            return MAPPER.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo generar el JSON", e);
        }
    }

    private static Map<String, Object> summary(AnalysisReport report, LocalDateTime timestamp) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total_files", report.totalFiles());
        summary.put("checks_executed", report.checksRun().size());
        summary.put("checks_available", report.checksRun().size() + report.checksSkipped().size());
        summary.put("checks_skipped", report.checksSkipped());
        summary.put("elapsed_seconds", Math.round(report.elapsed().toMillis() / 10.0) / 100.0);
        summary.put("timestamp", timestamp.toString());
        summary.put("complete", report.isComplete());
        summary.put("total_issues", report.findings().size());
        summary.put("known_issues", report.known());
        summary.put("errors", report.withSeverity(Severity.ERROR).size());
        summary.put("warnings", report.withSeverity(Severity.WARNING).size());
        summary.put("infos", report.withSeverity(Severity.INFO).size());
        return summary;
    }

    private static List<Map<String, Object>> toMaps(List<Finding> findings) {
        return findings.stream().map(JsonReport::toMap).toList();
    }

    private static Map<String, Object> toMap(Finding finding) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("check", finding.check());
        map.put("severity", finding.severity().label());
        map.put("message", finding.message());
        map.put("file", finding.file().toString());
        map.put("line", finding.line());
        return map;
    }

    private static Map<String, Object> toMap(AnalysisFailure failure) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("source", failure.source());
        map.put("file", failure.file().map(Object::toString).orElse(null));
        map.put("message", failure.message());
        return map;
    }

    private static String moduleName(Finding finding) {
        return finding.file().getFileName().toString().replaceFirst("\\.java$", "");
    }
}
