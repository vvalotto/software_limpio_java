package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ParameterModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Métodos que usan más los datos de otro objeto que los propios.
 *
 * <p>El otro tiene que ser una clase del proyecto, porque la solución es mover el método allí. No
 * cuentan los métodos que redefinen a otro: están donde lo pide la clase base.
 */
public final class FeatureEnvyAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_HOURS = 1.5;

    @Override
    public String id() {
        return "feature_envy";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int min = config.limit(Limit.MIN_FEATURE_ENVY_ACCESSES);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            for (MethodModel method : type.methods()) {
                envied(type, method, project)
                        .filter(parameter -> parameter.uses() >= min)
                        .filter(parameter -> parameter.uses() > method.usage().ownAccesses())
                        .ifPresent(parameter -> findings.add(finding(type, method, parameter)));
            }
        }
        return findings;
    }

    private static Optional<ParameterModel> envied(
            TypeModel type, MethodModel method, ProjectModel project) {
        if (method.isOverride()) {
            return Optional.empty();
        }
        return method.parameters().stream()
                .filter(parameter ->
                        project.find(parameter.typeName(), type)
                                .filter(other -> !other.equals(type))
                                .isPresent())
                .max(Comparator.comparingInt(ParameterModel::uses));
    }

    private Finding finding(TypeModel type, MethodModel method, ParameterModel parameter) {
        int own = method.usage().ownAccesses();
        return DesignFinding.of(id(), type)
                .at(method)
                .measured(parameter.uses(), own)
                .breaks(SolidPrinciple.S, "FeatureEnvy")
                .suggest(
                        "Conviene mover ese cálculo a '%s'.".formatted(parameter.type()),
                        EFFORT_HOURS)
                .say(
                        "'%s' usa %d veces lo de '%s' y %d lo propio."
                                .formatted(
                                        Names.of(type, method),
                                        parameter.uses(),
                                        parameter.name(),
                                        own));
    }
}
