package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.Layers;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.PackageModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/** Clases que usan una capa de la que su capa no puede depender. */
public final class LayerViolationsMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "layer_violations";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        Layers layers = config.layers();
        if (layers.isEmpty()) {
            return List.of();
        }
        List<MetricResult> results = new ArrayList<>();
        int total = 0;
        for (PackageModel each : project.packages()) {
            for (TypeModel type : each.types()) {
                List<String> forbidden = forbidden(type, layers);
                if (!forbidden.isEmpty()) {
                    total += forbidden.size();
                    results.add(violation(type, forbidden, layers));
                }
            }
        }
        results.add(
                Reading.of(id(), "LayerViolations", MetricResult.PROJECT, total)
                        .atMost(0)
                        .asTotal()
                        .say("Dependencias prohibidas entre capas: %d", total));
        return results;
    }

    private static List<String> forbidden(TypeModel type, Layers layers) {
        return layers.of(type.packageName())
                .map(layer ->
                        type.dependencies().stream()
                                .filter(dependency ->
                                        layers.of(TypeModel.packageOf(dependency))
                                                .filter(other -> !layers.allows(layer, other))
                                                .isPresent())
                                .sorted()
                                .toList())
                .orElse(List.of());
    }

    private MetricResult violation(TypeModel type, List<String> forbidden, Layers layers) {
        String layer = layers.of(type.packageName()).orElseThrow();
        List<String> allowed = layers.allowed().get(layer);
        return Reading.of(id(), "LayerViolation", type.name(), forbidden.size())
                .atMost(0)
                .criticalAbove(0)
                .say(
                        "La capa '%s' solo puede depender de %s, pero usa %s",
                        layer,
                        allowed.isEmpty() ? "sí misma" : String.join(", ", allowed),
                        String.join(", ", forbidden));
    }
}
