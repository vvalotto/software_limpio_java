package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.Threshold;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;
import java.util.stream.Stream;

/** Paquetes que concentran demasiados tipos o de los que depende demasiado código. */
public final class GodPackageMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "god_package";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        double maxTypes = config.threshold(Threshold.MAX_PACKAGE_CLASSES);
        double maxDependents = config.threshold(Threshold.MAX_PACKAGE_CA);
        return project.packages().stream()
                .flatMap(each ->
                        Stream.of(
                                Reading.of(
                                                id(),
                                                "GodPackage.Classes",
                                                each.name(),
                                                each.types().size())
                                        .atMost(maxTypes)
                                        .say(
                                                "Tiene %d tipos (máximo %.0f)",
                                                each.types().size(), maxTypes),
                                Reading.of(id(), "GodPackage.Ca", each.name(), each.afferent())
                                        .atMost(maxDependents)
                                        .say(
                                                "Paquetes que lo usan: %d (máximo %.0f)",
                                                each.afferent(), maxDependents)))
                .toList();
    }
}
