package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Complejidad total de una clase (WMC): la suma de la complejidad ciclomática de sus métodos.
 *
 * <p>No cuentan los getters y setters, que en Python no existen como métodos.
 */
public final class ClassComplexityAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_POINT = 0.3;

    @Override
    public String id() {
        return "wmc";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_WMC);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            int complexity =
                    type.executables().stream()
                            .filter(method -> !method.isAccessor())
                            .mapToInt(MethodModel::complexity)
                            .sum();
            if (complexity > max) {
                findings.add(
                        DesignFinding.of(id(), type)
                                .criticalIf(true)
                                .measured(complexity, max)
                                .suggest(
                                        "Conviene simplificar los métodos con más condiciones o"
                                                + " llevarlos a otra clase.",
                                        (complexity - max) * EFFORT_PER_POINT)
                                .say(
                                        ("Los métodos de '%s' suman una complejidad de %d,"
                                                        + " con un máximo de %d.")
                                                .formatted(type.simpleName(), complexity, max)));
            }
        }
        return findings;
    }
}
