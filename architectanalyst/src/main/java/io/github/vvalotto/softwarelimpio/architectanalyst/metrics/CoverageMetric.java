package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.Threshold;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ModuleModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Porcentaje de líneas cubiertas por las pruebas, según el reporte de JaCoCo. */
public final class CoverageMetric implements ArchitectureMetric {

    private static final String METRIC = "coverage";

    @Override
    public String id() {
        return "coverage";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        if (project.modules().isEmpty()) {
            return List.of();
        }
        double min = config.threshold(Threshold.MIN_COVERAGE);
        try {
            double percent = percent(project, config);
            return List.of(
                    Reading.of(id(), METRIC, MetricResult.PROJECT, Math.round(percent * 10) / 10.0)
                            .atLeast(min)
                            .say(
                                    "Las pruebas cubren el %.1f %% de las líneas (mínimo %.0f %%)",
                                    percent, min));
        } catch (UnusableReportException e) {
            return List.of(
                    Reading.missing(id(), METRIC, MetricResult.PROJECT)
                            .say("No se pudo medir la cobertura: %s", e.getMessage()));
        }
    }

    private static double percent(ProjectModel project, ArchitectAnalystConfig config)
            throws UnusableReportException {
        if (config.coverageReport().isPresent()) {
            Instant latest =
                    project.modules().stream()
                            .map(ModuleModel::compiledAt)
                            .max(Comparator.naturalOrder())
                            .orElse(Instant.MIN);
            return JacocoReport.read(config.coverageReport().get(), latest).percent();
        }
        JacocoReport total = JacocoReport.EMPTY;
        for (ModuleModel module : project.modules()) {
            total = total.plus(JacocoReport.of(module));
        }
        return total.percent();
    }
}
