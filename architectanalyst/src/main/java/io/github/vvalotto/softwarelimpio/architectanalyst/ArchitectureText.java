package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;

/** Reporte para leer en la terminal. */
final class ArchitectureText {

    /** Columnas de la tabla de paquetes: título y métrica que muestran. */
    private static final List<Map.Entry<String, String>> COLUMNS =
            List.of(
                    Map.entry("Tipos", "GodPackage.Classes"),
                    Map.entry("Ca", "Ca"),
                    Map.entry("Ce", "Ce"),
                    Map.entry("I", "I"),
                    Map.entry("A", "A"),
                    Map.entry("D", "D"),
                    Map.entry("H", "H"));

    private final StringBuilder text = new StringBuilder();
    private final ArchitectureReport report;
    private final String prefix;

    private ArchitectureText(ArchitectureReport report) {
        this.report = report;
        this.prefix = commonPrefix(report);
    }

    static String render(ArchitectureReport report, String sprint) {
        ArchitectureText writer = new ArchitectureText(report);
        if (report.isComplete()) {
            writer.packages();
            writer.findings("Críticos", Severity.CRITICAL);
            writer.findings("Avisos", Severity.WARNING);
            writer.trends();
        } else {
            writer.failures();
        }
        writer.summary(sprint);
        return writer.text.toString();
    }

    private void packages() {
        Map<String, Map<String, MetricResult>> rows = new TreeMap<>();
        for (MetricResult result : report.results()) {
            if (COLUMNS.stream().anyMatch(column -> column.getValue().equals(result.metric()))) {
                rows.computeIfAbsent(result.module(), key -> new TreeMap<>())
                        .put(result.metric(), result);
            }
        }
        if (rows.isEmpty()) {
            return;
        }
        int removed = prefix.isEmpty() ? 0 : prefix.length() + 1;
        int width = rows.keySet().stream().mapToInt(String::length).max().orElseThrow() - removed;
        title(prefix.isEmpty() ? "Paquetes" : "Paquetes de " + prefix);
        line(row("", width, COLUMNS.stream().map(Map.Entry::getKey).toList()));
        rows.forEach((name, metrics) ->
                line(
                        row(
                                name.substring(removed),
                                width,
                                COLUMNS.stream()
                                        .map(column -> cell(metrics.get(column.getValue())))
                                        .toList())));
        line(
                "  Ca: paquetes que lo usan. Ce: paquetes que usa. I: inestabilidad."
                        + " A: abstracción.");
        line("  D: distancia a la secuencia principal. H: cohesión relacional.");
    }

    private static String row(String name, int width, List<String> cells) {
        StringBuilder row = new StringBuilder(String.format("  %-" + width + "s", name));
        cells.forEach(cell -> row.append(String.format(" %6s", cell)));
        return row.toString();
    }

    private static String cell(MetricResult result) {
        return result == null ? "-" : number(result.value());
    }

    private void findings(String title, Severity severity) {
        List<MetricResult> results = report.withSeverity(severity);
        if (results.isEmpty()) {
            return;
        }
        title(title);
        for (MetricResult result : results) {
            line("  %s: %s (%s)".formatted(result.module(), result.message(), result.check()));
        }
    }

    private void trends() {
        report.comparedWith()
                .ifPresentOrElse(
                        previous -> {
                            title("Cambios desde " + previous.title());
                            List<MetricResult> worse = report.withTrend(Trend.DEGRADING);
                            List<MetricResult> better = report.withTrend(Trend.IMPROVING);
                            worse.forEach(result -> change("empeora", result));
                            better.forEach(result -> change("mejora", result));
                            if (worse.isEmpty() && better.isEmpty()) {
                                line("  Ninguna métrica mejoró ni empeoró.");
                            }
                        },
                        () -> {
                            title("Cambios");
                            line("  No hay una corrida anterior con la que comparar.");
                        });
    }

    private void change(String verb, MetricResult result) {
        line(
                "  %-8s %s: %s de %s a %s"
                        .formatted(
                                verb,
                                result.module(),
                                result.metric(),
                                number(result.previous()),
                                number(result.value())));
    }

    private void failures() {
        title("ANÁLISIS INCOMPLETO. No se pudo analizar");
        for (AnalysisFailure failure : report.failures()) {
            line(
                    "  %s: %s (%s)"
                            .formatted(
                                    failure.file().map(Path::toString).orElse("todo el proyecto"),
                                    failure.message(),
                                    failure.source()));
        }
    }

    private void summary(String sprint) {
        line("");
        line(
                String.format(
                        Locale.ROOT,
                        "ArchitectAnalyst%s: %d archivos, %d críticos, %d advertencias en %.1f s",
                        sprint == null ? "" : " " + sprint,
                        report.totalFiles(),
                        report.withSeverity(Severity.CRITICAL).size(),
                        report.withSeverity(Severity.WARNING).size(),
                        report.elapsed().toMillis() / 1000.0));
    }

    private void title(String title) {
        line("");
        line(title);
    }

    /** Quita de los nombres la parte que comparten todos los paquetes, que ya está en el título. */
    private void line(String line) {
        text.append(prefix.isEmpty() ? line : line.replace(prefix + ".", ""))
                .append(System.lineSeparator());
    }

    private static String commonPrefix(ArchitectureReport report) {
        return report.results().stream()
                .filter(result -> result.check().equals("coupling"))
                .map(MetricResult::module)
                .map(ArchitectureText::parent)
                .reduce(ArchitectureText::common)
                .orElse("");
    }

    private static String common(String one, String other) {
        String prefix = one;
        while (!(other + ".").startsWith(prefix + ".") && !prefix.isEmpty()) {
            prefix = parent(prefix);
        }
        return prefix;
    }

    private static String parent(String name) {
        return name.substring(0, Math.max(0, name.lastIndexOf('.')));
    }

    /** Dos decimales como máximo, y ninguno si es entero. */
    private static String number(OptionalDouble value) {
        return value.isPresent()
                ? String.format(Locale.ROOT, "%.2f", value.getAsDouble()).replaceFirst("\\.00$", "")
                : "-";
    }
}
