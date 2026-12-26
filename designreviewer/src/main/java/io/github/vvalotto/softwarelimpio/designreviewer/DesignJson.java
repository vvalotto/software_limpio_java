package io.github.vvalotto.softwarelimpio.designreviewer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Reporte JSON con la misma estructura que la versión Python.
 *
 * <p>Agrega {@code line} en cada resultado, {@code summary.complete}, {@code summary.known_issues}
 * y {@code failures}. {@code summary.should_block} solo puede ser verdadero si el proyecto activó
 * el bloqueo.
 */
final class DesignJson {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private DesignJson() {}

    static String render(AnalysisReport report, boolean blocked, LocalDateTime timestamp) {
        List<Finding> criticals = report.withSeverity(Severity.CRITICAL);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("summary", summary(report, criticals, blocked, timestamp));
        root.put("results", toMaps(report.findings()));
        root.put(
                "failures",
                report.failures().stream()
                        .map(failure -> {
                            Map<String, Object> map = new LinkedHashMap<>();
                            map.put("source", failure.source());
                            map.put("file", failure.file().map(Path::toString).orElse(null));
                            map.put("message", failure.message());
                            return map;
                        })
                        .toList());
        Map<String, Object> bySeverity = new LinkedHashMap<>();
        bySeverity.put("critical", toMaps(criticals));
        bySeverity.put("warning", toMaps(report.withSeverity(Severity.WARNING)));
        bySeverity.put("info", toMaps(report.withSeverity(Severity.INFO)));
        root.put("by_severity", bySeverity);
        root.put(
                "by_module",
                report.findings().stream()
                        .collect(
                                Collectors.groupingBy(
                                        DesignJson::moduleName,
                                        TreeMap::new,
                                        Collectors.mapping(
                                                DesignJson::toMap, Collectors.toList()))));
        root.put("by_solid_principle", byPrinciple(report.findings()));
        try {
            return MAPPER.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo generar el JSON", e);
        }
    }

    private static Map<String, Object> summary(
            AnalysisReport report,
            List<Finding> criticals,
            boolean blocked,
            LocalDateTime timestamp) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total_files", report.totalFiles());
        summary.put("analyzers_executed", report.checksRun().size());
        summary.put("elapsed_seconds", Math.round(report.elapsed().toMillis() / 10.0) / 100.0);
        summary.put("timestamp", timestamp.toString());
        summary.put("complete", report.isComplete());
        summary.put("total_issues", report.findings().size());
        summary.put("known_issues", report.known());
        summary.put("blocking_issues", criticals.size());
        summary.put("warnings", report.withSeverity(Severity.WARNING).size());
        summary.put("infos", report.withSeverity(Severity.INFO).size());
        summary.put("should_block", blocked);
        Map<String, Object> effort = new LinkedHashMap<>();
        effort.put("blocking", DesignSummary.effort(criticals));
        effort.put("total", DesignSummary.effort(report.findings()));
        summary.put("estimated_effort_hours", effort);
        return summary;
    }

    private static Map<String, Object> byPrinciple(List<Finding> findings) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (SolidPrinciple principle : SolidPrinciple.values()) {
            List<Finding> own = DesignSummary.breaking(principle, findings);
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("count", own.size());
            entry.put("analyzers", DesignSummary.checks(own));
            result.put(principle.name(), entry);
        }
        return result;
    }

    private static List<Map<String, Object>> toMaps(List<Finding> findings) {
        return findings.stream().map(DesignJson::toMap).toList();
    }

    private static Map<String, Object> toMap(Finding finding) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("analyzer", finding.check());
        map.put("severity", finding.severity().label());
        map.put("message", finding.message());
        map.put("file", finding.file().toString());
        map.put("line", finding.line());
        for (String detail :
                List.of(
                        DesignDetails.CLASS,
                        DesignDetails.CURRENT_VALUE,
                        DesignDetails.THRESHOLD,
                        DesignDetails.EFFORT,
                        DesignDetails.PRINCIPLE,
                        DesignDetails.SMELL,
                        DesignDetails.SUGGESTION)) {
            map.put(detail, finding.details().get(detail));
        }
        return map;
    }

    /** Carpeta y archivo, para distinguir archivos con el mismo nombre. */
    private static String moduleName(Finding finding) {
        Path file = finding.file();
        return Optional.ofNullable(file.getParent())
                .map(Path::getFileName)
                .map(folder -> folder + "/" + file.getFileName())
                .orElse(file.toString());
    }
}
