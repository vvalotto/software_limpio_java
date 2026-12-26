package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.List;

/** Acoplamiento entre objetos (CBO): de cuántas clases ajenas depende cada una. */
public final class CouplingAnalyzer implements DesignAnalyzer {

    @Override
    public String id() {
        return "cbo";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        return project.types().stream()
                .filter(type -> type.references().size() > config.limit(Limit.MAX_CBO))
                .map(type -> finding(type, config.limit(Limit.MAX_CBO)))
                .toList();
    }

    private Finding finding(TypeModel type, int max) {
        int coupling = type.references().size();
        return DesignFinding.of(id(), type)
                .criticalIf(true)
                .measured(coupling, max)
                .suggest(
                        "Conviene depender de menos clases: agrupar colaboradores o mover"
                                + " responsabilidades.",
                        (coupling - max) * 0.5)
                .say(
                        "'%s' depende de %d clases, con un máximo de %d: %s."
                                .formatted(
                                        type.simpleName(),
                                        coupling,
                                        max,
                                        Names.list(type.references())));
    }
}
