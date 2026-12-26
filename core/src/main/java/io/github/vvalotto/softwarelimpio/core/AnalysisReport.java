package io.github.vvalotto.softwarelimpio.core;

import java.time.Duration;
import java.util.List;

/**
 * Resultado de una corrida.
 *
 * @param totalFiles archivos recibidos para analizar
 * @param checksRun verificaciones ejecutadas
 * @param checksSkipped verificaciones disponibles que no se ejecutaron
 * @param findings hallazgos, en orden de lectura
 * @param known hallazgos que no se informan porque están en la línea de base
 * @param failures lo que no se pudo analizar
 * @param elapsed duración de la corrida
 */
public record AnalysisReport(
        int totalFiles,
        List<String> checksRun,
        List<String> checksSkipped,
        List<Finding> findings,
        int known,
        List<AnalysisFailure> failures,
        Duration elapsed) {

    public AnalysisReport {
        checksRun = List.copyOf(checksRun);
        checksSkipped = List.copyOf(checksSkipped);
        findings = findings.stream().sorted(Finding.READING_ORDER).toList();
        failures = List.copyOf(failures);
    }

    /** Devuelve el mismo reporte sin los hallazgos de la línea de base. */
    public AnalysisReport withoutKnown(Baseline baseline) {
        List<Finding> fresh = baseline.fresh(findings);
        return new AnalysisReport(
                totalFiles,
                checksRun,
                checksSkipped,
                fresh,
                findings.size() - fresh.size(),
                failures,
                elapsed);
    }

    /** Indica si se pudo analizar todo lo pedido. */
    public boolean isComplete() {
        return failures.isEmpty();
    }

    /** Hallazgos de una gravedad. */
    public List<Finding> withSeverity(Severity severity) {
        return findings.stream().filter(finding -> finding.severity() == severity).toList();
    }
}
