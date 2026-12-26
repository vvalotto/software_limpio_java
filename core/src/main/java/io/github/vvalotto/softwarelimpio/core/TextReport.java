package io.github.vvalotto.softwarelimpio.core;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Reporte para leer en la terminal. */
public final class TextReport {

    private TextReport() {}

    /** Convierte el reporte a texto; {@code agent} es el nombre que lo encabeza. */
    public static String render(String agent, AnalysisReport report) {
        StringBuilder text = new StringBuilder();
        int criticals = report.withSeverity(Severity.CRITICAL).size();
        Path current = null;
        for (Finding finding : report.findings()) {
            if (!Objects.equals(current, finding.file())) {
                current = finding.file();
                text.append(System.lineSeparator()).append(current).append(System.lineSeparator());
            }
            text.append(
                    String.format(
                            Locale.ROOT,
                            "  %5d  %-8s %s (%s)%n",
                            finding.line(),
                            name(finding.severity()),
                            finding.message(),
                            finding.check()));
            if (finding.details().get("suggestion") instanceof String suggestion) {
                text.append(String.format("                  %s%n", suggestion));
            }
        }
        if (!report.isComplete()) {
            text.append(String.format("%nANÁLISIS INCOMPLETO. No se pudo analizar:%n"));
            for (AnalysisFailure failure : report.failures()) {
                text.append(
                        String.format(
                                "  %s: %s (%s)%n",
                                failure.file().map(Path::toString).orElse("todos los archivos"),
                                failure.message(),
                                failure.source()));
            }
        }
        text.append(
                String.format(
                        Locale.ROOT,
                        "%n%s: %d archivos, %d %s, %d advertencias en %.1f s%n",
                        agent,
                        report.totalFiles(),
                        criticals > 0 ? criticals : report.withSeverity(Severity.ERROR).size(),
                        criticals > 0 ? "críticos" : "errores",
                        report.withSeverity(Severity.WARNING).size(),
                        report.elapsed().toMillis() / 1000.0));
        if (report.known() > 0) {
            text.append(
                    String.format(
                            "No se muestran %d hallazgos que ya estaban en la línea de base%n",
                            report.known()));
        }
        text.append("Verificaciones ejecutadas: ").append(names(report.checksRun()));
        if (!report.checksSkipped().isEmpty()) {
            text.append(". Omitidas: ").append(names(report.checksSkipped()));
        }
        return text.append(System.lineSeparator()).toString();
    }

    private static String names(List<String> checks) {
        return checks.isEmpty() ? "ninguna" : String.join(", ", checks);
    }

    private static String name(Severity severity) {
        return switch (severity) {
            case INFO -> "nota";
            case WARNING -> "aviso";
            case ERROR -> "error";
            case CRITICAL -> "crítico";
        };
    }
}
