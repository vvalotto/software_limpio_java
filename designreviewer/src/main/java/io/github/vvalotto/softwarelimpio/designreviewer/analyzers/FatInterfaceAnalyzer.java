package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.Body;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/** Interfaces con demasiados métodos (ISP). Los {@code default} y {@code static} no cuentan. */
public final class FatInterfaceAnalyzer implements DesignAnalyzer {

    @Override
    public String id() {
        return "fat_interface";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_ABSTRACT_METHODS);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            int count = abstractMethods(type);
            if (count > max) {
                findings.add(
                        DesignFinding.of(id(), type)
                                .criticalIf(count > max * 2)
                                .measured(count, max)
                                .breaks(SolidPrinciple.I, "FatInterface")
                                .suggest(
                                        "Conviene separarla en interfaces más chicas, una por tipo"
                                                + " de cliente.",
                                        count - max)
                                .say(
                                        "'%s' obliga a implementar %d métodos, con un máximo de %d."
                                                .formatted(type.simpleName(), count, max)));
            }
        }
        return findings;
    }

    private static int abstractMethods(TypeModel type) {
        if (type.kind() == TypeKind.ANNOTATION || !type.isAbstract()) {
            return 0;
        }
        return (int) type.methods().stream().filter(method -> method.body() == Body.NONE).count();
    }
}
