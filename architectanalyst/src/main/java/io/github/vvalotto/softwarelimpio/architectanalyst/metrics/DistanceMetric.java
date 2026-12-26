package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.Threshold;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;

/**
 * D = |A + I - 1|: distancia al equilibrio entre abstracción y estabilidad. Omite los paquetes
 * aislados.
 */
public final class DistanceMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "distance";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        double warning = config.threshold(Threshold.MAX_DISTANCE_WARNING);
        double critical = config.threshold(Threshold.MAX_DISTANCE_CRITICAL);
        return project.packages().stream()
                .filter(each -> each.instability().isPresent())
                .map(each -> {
                    double instability = each.instability().getAsDouble();
                    double abstractness = each.abstractness();
                    double value = Math.abs(abstractness + instability - 1);
                    return Reading.of(id(), "D", each.name(), value)
                            .atMost(warning)
                            .criticalAbove(critical)
                            .say(
                                    "Distancia %.2f (máximo %.2f). %s",
                                    value, warning, zone(instability, abstractness));
                })
                .toList();
    }

    private static String zone(double instability, double abstractness) {
        return abstractness + instability < 1
                ? "Otros paquetes dependen de él y tiene pocas abstracciones: es difícil de cambiar"
                : "Tiene más abstracciones de las que se usan";
    }
}
