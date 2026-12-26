package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.Body;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Clases que anulan un método heredado que funcionaba (LSP).
 *
 * <p>Solo compara con clases del proyecto. Redefinir un método abstracto o que ya estaba vacío no
 * cuenta: ahí no se rechaza nada.
 */
public final class RefusedBequestAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_HOURS = 2;

    @Override
    public String id() {
        return "refused_bequest";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            for (MethodModel method : type.methods()) {
                if (method.body() == Body.EMPTY || method.body() == Body.REFUSES) {
                    refusedParent(type, method, project)
                            .ifPresent(parent -> findings.add(finding(type, method, parent)));
                }
            }
        }
        return findings;
    }

    private Finding finding(TypeModel type, MethodModel method, TypeModel parent) {
        return DesignFinding.of(id(), type)
                .at(method)
                .measured(1, 0)
                .breaks(SolidPrinciple.L, "RefusedBequest")
                .suggest(
                        ("Si no puede cumplir lo que promete '%s', conviene usar composición"
                                        + " en lugar de herencia.")
                                .formatted(parent.simpleName()),
                        EFFORT_HOURS)
                .say(
                        "'%s' anula el método '%s' que hereda de '%s': no puede reemplazarla."
                                .formatted(type.simpleName(), method.name(), parent.simpleName()));
    }

    /** El ancestro más cercano que define el método, si allí hacía algo. */
    private static Optional<TypeModel> refusedParent(
            TypeModel type, MethodModel method, ProjectModel project) {
        if (method.isStatic()) {
            return Optional.empty();
        }
        Set<String> visited = new HashSet<>();
        Optional<TypeModel> parent = parentOf(type, project);
        while (parent.isPresent() && visited.add(parent.get().name())) {
            Optional<MethodModel> inherited =
                    parent.get().methods().stream().filter(method::hasSameSignature).findFirst();
            if (inherited.isPresent()) {
                return inherited.get().body() == Body.REAL ? parent : Optional.empty();
            }
            parent = parentOf(parent.get(), project);
        }
        return Optional.empty();
    }

    private static Optional<TypeModel> parentOf(TypeModel type, ProjectModel project) {
        return type.superclass().flatMap(name -> project.find(name, type));
    }
}
