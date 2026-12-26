package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;

/** Métodos y constructores con demasiadas líneas. */
public final class LongMethodAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_LINE = 0.05;

    @Override
    public String id() {
        return "long_method";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_METHOD_LINES);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            for (MethodModel method : type.executables()) {
                if (method.lines() > max) {
                    findings.add(
                            DesignFinding.of(id(), type)
                                    .at(method)
                                    .measured(method.lines(), max)
                                    .breaks(SolidPrinciple.S, "LongMethod")
                                    .suggest(
                                            "Conviene extraer partes en métodos con nombre propio.",
                                            (method.lines() - max) * EFFORT_PER_LINE)
                                    .say(
                                            "'%s' tiene %d líneas, con un máximo de %d."
                                                    .formatted(
                                                            Names.of(type, method),
                                                            method.lines(),
                                                            max)));
                }
            }
        }
        return findings;
    }
}
