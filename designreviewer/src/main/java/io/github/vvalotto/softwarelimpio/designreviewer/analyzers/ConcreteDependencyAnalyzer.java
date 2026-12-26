package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/** Clases que crean sus colaboradores en lugar de recibirlos (DIP). */
public final class ConcreteDependencyAnalyzer implements DesignAnalyzer {

    @Override
    public String id() {
        return "concrete_dependency";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_CONCRETE_DEPENDENCIES);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            List<String> created =
                    type.createdCollaborators().stream()
                            .filter(name -> !isValue(name, type, project))
                            .toList();
            if (created.size() > max) {
                findings.add(
                        DesignFinding.of(id(), type)
                                .measured(created.size(), max)
                                .breaks(SolidPrinciple.D, "ConcreteDependency")
                                .suggest(
                                        "Conviene recibirlos en el constructor, declarados con una"
                                                + " interfaz.",
                                        created.size() - max)
                                .say(
                                        ("'%s' crea %d colaboradores al construirse,"
                                                        + " con un máximo de %d: %s.")
                                                .formatted(
                                                        type.simpleName(),
                                                        created.size(),
                                                        max,
                                                        Names.list(created))));
            }
        }
        return findings;
    }

    /** Un {@code record} es un valor, no un colaborador que haya que inyectar. */
    private static boolean isValue(String name, TypeModel from, ProjectModel project) {
        return project.find(name, from).filter(type -> type.kind() == TypeKind.RECORD).isPresent();
    }
}
