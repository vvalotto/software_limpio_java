package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Métodos y constructores con demasiados parámetros.
 *
 * <p>No cuentan los {@code record}, cuyos componentes son sus datos, ni los métodos que redefinen a
 * otro: el problema está en el original.
 */
public final class LongParameterListAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_PARAMETER = 0.5;

    @Override
    public String id() {
        return "long_parameter_list";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_PARAMETERS);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            List<MethodModel> candidates =
                    type.kind() == TypeKind.RECORD ? type.methods() : type.executables();
            for (MethodModel method : candidates) {
                int count = count(method);
                if (count > max && !method.isOverride()) {
                    findings.add(finding(type, method, count, max));
                }
            }
        }
        return findings;
    }

    private static int count(MethodModel method) {
        return (int)
                method.parameters().stream().filter(parameter -> !parameter.isVarargs()).count();
    }

    private Finding finding(TypeModel type, MethodModel method, int count, int max) {
        return DesignFinding.of(id(), type)
                .at(method)
                .measured(count, max)
                .smell("LongParameterList")
                .suggest(
                        "Conviene agrupar los que van juntos en un record.",
                        (count - max) * EFFORT_PER_PARAMETER)
                .say(
                        "'%s' recibe %d parámetros, con un máximo de %d."
                                .formatted(Names.of(type, method), count, max));
    }
}
