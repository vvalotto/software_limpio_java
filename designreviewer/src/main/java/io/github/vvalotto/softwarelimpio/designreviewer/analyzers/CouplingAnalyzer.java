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
 * Acoplamiento entre objetos (CBO): de cuántas clases del proyecto depende cada una.
 *
 * <p>Las de un framework no cuentan: depender de ellas no se evita con otro diseño, y de cuántos
 * paquetes importa un archivo se ocupa {@code fan_out}.
 */
public final class CouplingAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_CLASS = 0.5;

    @Override
    public String id() {
        return "cbo";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_CBO);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            List<String> dependencies =
                    type.references().stream()
                            .flatMap(name -> project.find(name, type).stream())
                            .map(TypeModel::name)
                            .distinct()
                            .toList();
            if (dependencies.size() > max) {
                findings.add(finding(type, dependencies, max));
            }
        }
        return findings;
    }

    private Finding finding(TypeModel type, List<String> dependencies, int max) {
        int coupling = dependencies.size();
        return DesignFinding.of(id(), type)
                .criticalIf(true)
                .measured(coupling, max)
                .suggest(
                        "Conviene depender de menos clases: agrupar colaboradores o mover"
                                + " responsabilidades.",
                        (coupling - max) * EFFORT_PER_CLASS)
                .say(
                        "'%s' depende de %d clases del proyecto, con un máximo de %d: %s."
                                .formatted(
                                        type.simpleName(),
                                        coupling,
                                        max,
                                        Names.list(dependencies)));
    }
}
