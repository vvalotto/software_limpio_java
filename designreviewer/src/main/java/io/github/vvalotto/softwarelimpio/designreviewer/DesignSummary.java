package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.util.List;
import java.util.Locale;

/** Resumen por principio (SOLID Scorecard) y esfuerzo estimado. */
final class DesignSummary {

    private DesignSummary() {}

    /** Texto para la terminal; vacío si no hay hallazgos. */
    static String render(AnalysisReport report) {
        if (report.findings().isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder(String.format("%nSOLID Scorecard%n"));
        for (SolidPrinciple principle : SolidPrinciple.values()) {
            text.append(
                    String.format(
                            "  %s  %-44s %s%n",
                            principle.name(),
                            principle.title(),
                            score(principle, breaking(principle, report.findings()))));
        }
        return text.append(
                        String.format(
                                Locale.ROOT,
                                "Esfuerzo estimado: %.1f h, de las cuales %.1f h son de hallazgos"
                                        + " críticos%n",
                                effort(report.findings()),
                                effort(report.withSeverity(Severity.CRITICAL))))
                .toString();
    }

    /** Ninguna verificación mide el principio abierto/cerrado: un cero parecería un aprobado. */
    private static String score(SolidPrinciple principle, List<Finding> findings) {
        if (principle == SolidPrinciple.O) {
            return "no se verifica";
        }
        return findings.isEmpty()
                ? "0"
                : findings.size() + " (" + String.join(", ", checks(findings)) + ")";
    }

    static List<Finding> breaking(SolidPrinciple principle, List<Finding> findings) {
        return findings.stream()
                .filter(finding ->
                        principle.name().equals(finding.details().get(DesignDetails.PRINCIPLE)))
                .toList();
    }

    static List<String> checks(List<Finding> findings) {
        return findings.stream().map(Finding::check).distinct().sorted().toList();
    }

    static double effort(List<Finding> findings) {
        double total =
                findings.stream()
                        .mapToDouble(finding ->
                                finding.details().get(DesignDetails.EFFORT) instanceof Double hours
                                        ? hours
                                        : 0)
                        .sum();
        return Math.round(total * 10) / 10.0;
    }
}
