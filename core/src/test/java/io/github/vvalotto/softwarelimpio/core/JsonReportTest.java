package io.github.vvalotto.softwarelimpio.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class JsonReportTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Test
    void keepsTheStructureOfThePythonVersion() throws IOException {
        JsonNode json =
                render(
                        List.of(
                                new Finding(
                                        "style", Severity.WARNING, "m", Path.of("src/A.java"), 7)),
                        List.of());

        assertEquals(
                List.of("summary", "results", "failures", "by_severity", "by_module"), names(json));
        assertEquals(
                List.of(
                        "total_files",
                        "checks_executed",
                        "checks_available",
                        "checks_skipped",
                        "elapsed_seconds",
                        "timestamp",
                        "complete",
                        "total_issues",
                        "known_issues",
                        "errors",
                        "warnings",
                        "infos"),
                names(json.get("summary")));
        assertEquals(
                List.of("check", "severity", "message", "file", "line"),
                names(json.at("/results/0")));
        assertEquals("warning", json.at("/results/0/severity").asText());
        assertEquals(List.of("errors", "warnings", "infos"), names(json.get("by_severity")));
        assertEquals(7, json.at("/by_module/A/0/line").asInt());
        assertEquals(1.24, json.at("/summary/elapsed_seconds").asDouble());
        assertTrue(json.at("/summary/complete").asBoolean());
    }

    @Test
    void saysWhenTheAnalysisIsIncomplete() throws IOException {
        JsonNode json =
                render(
                        List.of(),
                        List.of(new AnalysisFailure("PMD", Optional.empty(), "se rompió")));

        assertFalse(json.at("/summary/complete").asBoolean());
        assertEquals("se rompió", json.at("/failures/0/message").asText());
        assertTrue(json.at("/failures/0/file").isNull());
        assertFalse(json.has("by_severity"));
    }

    private static JsonNode render(List<Finding> findings, List<AnalysisFailure> failures)
            throws IOException {
        AnalysisReport report =
                new AnalysisReport(
                        3,
                        List.of("style"),
                        List.of("complexity"),
                        findings,
                        0,
                        failures,
                        Duration.ofMillis(1236));
        return new ObjectMapper().readTree(JsonReport.render(report, NOW));
    }

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
