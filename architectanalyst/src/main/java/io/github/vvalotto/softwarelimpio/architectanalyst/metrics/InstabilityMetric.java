package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.Threshold;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.PackageModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;

/** I: parte de las relaciones de un paquete que son hacia afuera. Omite los paquetes aislados. */
public final class InstabilityMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "instability";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        double max = config.threshold(Threshold.MAX_INSTABILITY);
        return project.packages().stream()
                .filter(each -> each.instability().isPresent())
                .map(each ->
                        config.roles().isLeaf(each.name())
                                ? leaf(each, 1 - max)
                                : regular(each, max))
                .toList();
    }

    private MetricResult regular(PackageModel each, double max) {
        double value = each.instability().getAsDouble();
        if (each.afferent() == 0) {
            // Vale 1 por definición y no arrastra a nadie: es lo normal en un punto de entrada.
            return Reading.of(id(), "I", each.name(), value)
                    .say("Inestabilidad %.2f: nadie lo usa", value);
        }
        return Reading.of(id(), "I", each.name(), value)
                .atMost(max)
                .say(
                        "Inestabilidad %.2f (máximo %.2f): Ce = %d, Ca = %d",
                        value, max, each.efferent(), each.afferent());
    }

    /** De un paquete terminal se espera lo contrario: que nadie dependa de él. */
    private MetricResult leaf(PackageModel each, double min) {
        double value = each.instability().getAsDouble();
        return Reading.of(id(), "I", each.name(), value)
                .atLeast(min)
                .say(
                        "Es un paquete terminal con inestabilidad %.2f (mínimo %.2f): lo usan %d"
                                + " paquetes",
                        value, min, each.afferent());
    }
}
