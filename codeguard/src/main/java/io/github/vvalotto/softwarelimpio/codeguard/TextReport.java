package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Reporte para leer en la terminal. */
final class TextReport {

    private TextReport() {}

    static String render(AnalysisReport report) {
        StringBuilder text = new StringBuilder();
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
                        "%nCodeGuard: %d archivos, %d errores, %d advertencias en %.1f s%n",
                        report.totalFiles(),
                        report.withSeverity(Severity.ERROR).size(),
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
