package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;
import java.util.stream.Stream;

/** Ca y Ce: paquetes que usan a cada paquete y paquetes que usa. Solo informa. */
public final class CouplingMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "coupling";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        return project.packages().stream()
                .flatMap(each ->
                        Stream.of(
                                Reading.of(id(), "Ca", each.name(), each.afferent())
                                        .say("Paquetes que lo usan: %d", each.afferent()),
                                Reading.of(id(), "Ce", each.name(), each.efferent())
                                        .say("Paquetes que usa: %d", each.efferent())))
                .toList();
    }
}
