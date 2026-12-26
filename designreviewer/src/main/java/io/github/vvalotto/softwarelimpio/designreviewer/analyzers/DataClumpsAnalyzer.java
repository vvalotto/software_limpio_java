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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Grupos de parámetros que se repiten en varios métodos de una clase.
 *
 * <p>Las variantes de un método con el mismo nombre cuentan como una. No cuentan los constructores
 * ni los métodos que redefinen a otro.
 */
public final class DataClumpsAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_HOURS = 2;

    @Override
    public String id() {
        return "data_clumps";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int minSize = config.limit(Limit.MIN_DATA_CLUMP_SIZE);
        int minMethods = config.limit(Limit.MIN_DATA_CLUMP_OCCURRENCES);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            Map<MethodModel, Set<String>> signatures = signatures(type, minSize);
            List<Clump> clumps =
                    candidates(signatures, minSize).stream()
                            .map(parameters -> Clump.of(parameters, signatures))
                            .filter(clump -> clump.names().size() >= minMethods)
                            .toList();
            clumps.stream()
                    .filter(clump -> clumps.stream().noneMatch(clump::isPartOf))
                    .forEach(clump -> findings.add(finding(type, clump, minMethods)));
        }
        return findings;
    }

    private static Map<MethodModel, Set<String>> signatures(TypeModel type, int minSize) {
        Map<MethodModel, Set<String>> signatures = new LinkedHashMap<>();
        for (MethodModel method : type.methods()) {
            Set<String> parameters =
                    method.parameters().stream()
                            .filter(parameter -> !parameter.isVarargs())
                            .map(parameter -> parameter.declaredType() + " " + parameter.name())
                            .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!method.isOverride() && parameters.size() >= minSize) {
                signatures.put(method, parameters);
            }
        }
        return signatures;
    }

    /** Un grupo compartido es siempre la intersección de las firmas en las que aparece. */
    private static Set<Set<String>> candidates(
            Map<MethodModel, Set<String>> signatures, int minSize) {
        Set<Set<String>> candidates = new LinkedHashSet<>(signatures.values());
        Deque<Set<String>> pending = new ArrayDeque<>(candidates);
        while (!pending.isEmpty()) {
            Set<String> group = pending.pop();
            for (Set<String> signature : signatures.values()) {
                Set<String> common = new LinkedHashSet<>(group);
                common.retainAll(signature);
                if (common.size() >= minSize && candidates.add(common)) {
                    pending.push(common);
                }
            }
        }
        return candidates;
    }

    private Finding finding(TypeModel type, Clump clump, int minMethods) {
        return DesignFinding.of(id(), type)
                .at(clump.first())
                .measured(clump.names().size(), minMethods)
                .breaks(SolidPrinciple.S, "DataClumps")
                .suggest("Conviene crear un record que los reúna.", EFFORT_HOURS)
                .say(
                        "En '%s' los parámetros '%s' se repiten juntos en %d métodos: %s."
                                .formatted(
                                        type.simpleName(),
                                        String.join(", ", clump.parameters()),
                                        clump.names().size(),
                                        String.join(", ", clump.names())));
    }

    private record Clump(Set<String> parameters, MethodModel first, Set<String> names) {

        static Clump of(Set<String> parameters, Map<MethodModel, Set<String>> signatures) {
            List<MethodModel> methods =
                    signatures.entrySet().stream()
                            .filter(entry -> entry.getValue().containsAll(parameters))
                            .map(Map.Entry::getKey)
                            .toList();
            return new Clump(
                    parameters,
                    methods.get(0),
                    methods.stream()
                            .map(MethodModel::name)
                            .collect(Collectors.toCollection(LinkedHashSet::new)));
        }

        boolean isPartOf(Clump other) {
            return other.parameters.size() > parameters.size()
                    && other.parameters.containsAll(parameters);
        }
    }
}
