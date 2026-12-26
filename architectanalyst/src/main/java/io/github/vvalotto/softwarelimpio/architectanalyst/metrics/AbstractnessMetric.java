package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;

/** A: parte de los tipos de un paquete que son interfaces o clases abstractas. Solo informa. */
public final class AbstractnessMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "abstractness";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        return project.packages().stream()
                .map(each ->
                        Reading.of(id(), "A", each.name(), each.abstractness())
                                .say(
                                        "Tipos abstractos: %d de %d",
                                        each.abstractTypes(), each.types().size()))
                .toList();
    }
}
