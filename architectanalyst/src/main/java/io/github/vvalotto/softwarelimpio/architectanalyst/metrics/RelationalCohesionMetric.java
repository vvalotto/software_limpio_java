package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.Threshold;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;

/** H = (R + 1) / N: relaciones entre los tipos de un paquete. Omite los que tienen uno solo. */
public final class RelationalCohesionMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "relational_cohesion";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        double min = config.threshold(Threshold.MIN_RELATIONAL_COHESION);
        return project.packages().stream()
                .filter(each -> each.types().size() > 1)
                .map(each -> {
                    double value = (each.relations() + 1.0) / each.types().size();
                    return Reading.of(id(), "H", each.name(), value)
                            .atLeast(min)
                            .say(
                                    "Cohesión relacional %.2f (mínimo %.2f): %d relaciones entre"
                                            + " sus %d tipos",
                                    value, min, each.relations(), each.types().size());
                })
                .toList();
    }
}
