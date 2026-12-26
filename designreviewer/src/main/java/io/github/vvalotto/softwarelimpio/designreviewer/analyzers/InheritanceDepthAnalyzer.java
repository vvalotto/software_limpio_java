package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Jerarquías demasiado profundas (DIT).
 *
 * <p>Solo cuentan los ancestros del proyecto: la herencia que impone un framework no se elige.
 */
public final class InheritanceDepthAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_LEVEL = 2;

    @Override
    public String id() {
        return "dit";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_DIT);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            List<String> ancestors =
                    project.ancestors(type).stream().map(TypeModel::simpleName).toList();
            if (ancestors.size() > max) {
                findings.add(
                        DesignFinding.of(id(), type)
                                .criticalIf(true)
                                .measured(ancestors.size(), max)
                                .suggest(
                                        "Conviene reemplazar niveles de herencia por composición.",
                                        (ancestors.size() - max) * EFFORT_PER_LEVEL)
                                .say(
                                        "'%s' tiene %d ancestros, con un máximo de %d: %s."
                                                .formatted(
                                                        type.simpleName(),
                                                        ancestors.size(),
                                                        max,
                                                        String.join(", ", ancestors))));
            }
        }
        return findings;
    }
}
