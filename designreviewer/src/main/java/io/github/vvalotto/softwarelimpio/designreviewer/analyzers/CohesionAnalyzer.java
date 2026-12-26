package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Falta de cohesión (LCOM4): cuántos grupos de métodos sin relación hay en una clase.
 *
 * <p>Dos métodos están relacionados si usan un mismo atributo o si uno llama al otro. No cuentan
 * los grupos que solo tienen getters y setters, ni {@code equals}, {@code hashCode} y {@code
 * toString}, que tocan todos los atributos y taparían el problema.
 */
public final class CohesionAnalyzer implements DesignAnalyzer {

    private static final Set<String> OBJECT_METHODS =
            Set.of("equals/1", "hashCode/0", "toString/0");
    private static final double EFFORT_PER_GROUP = 1.5;

    @Override
    public String id() {
        return "lcom";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.maxLcom();
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            List<Group> groups = type.kind() == TypeKind.CLASS ? groups(type) : List.of();
            if (groups.size() > max) {
                findings.add(
                        DesignFinding.of(id(), type)
                                .measured(groups.size(), max)
                                .suggest(
                                        "Conviene dividirla, una clase por grupo.",
                                        (groups.size() - max) * EFFORT_PER_GROUP)
                                .say(
                                        "'%s' reúne %d grupos de métodos sin relación entre sí: %s."
                                                .formatted(
                                                        type.simpleName(),
                                                        groups.size(),
                                                        describe(groups))));
            }
        }
        return findings;
    }

    private static List<Group> groups(TypeModel type) {
        List<Group> singles =
                type.methods().stream()
                        .filter(method -> !method.isStatic())
                        .filter(method -> !OBJECT_METHODS.contains(method.callName()))
                        .map(Group::new)
                        .toList();
        return join(singles).stream().filter(Group::isRelevant).toList();
    }

    /** Al unirse, un grupo puede quedar relacionado con otros: se repite hasta que no cambie. */
    private static List<Group> join(List<Group> groups) {
        List<Group> result = new ArrayList<>();
        for (Group group : groups) {
            int before;
            do {
                before = result.size();
                result.removeIf(other -> other.touches(group) && group.absorb(other));
            } while (result.size() < before);
            result.add(group);
        }
        return result;
    }

    private static String describe(List<Group> groups) {
        return String.join(" | ", groups.stream().map(Group::names).sorted().toList());
    }

    /** Métodos relacionados y los atributos y llamadas que los unen. */
    private static final class Group {

        private final Map<String, MethodModel> methods = new HashMap<>();
        private final Set<String> fields = new HashSet<>();
        private final Set<String> calls = new HashSet<>();

        Group(MethodModel method) {
            methods.put(method.callName(), method);
            fields.addAll(method.fields());
            calls.addAll(method.calls());
        }

        boolean touches(Group other) {
            return shares(fields, other.fields)
                    || shares(calls, other.methods.keySet())
                    || shares(methods.keySet(), other.calls);
        }

        boolean absorb(Group other) {
            methods.putAll(other.methods);
            fields.addAll(other.fields);
            calls.addAll(other.calls);
            return true;
        }

        boolean isRelevant() {
            return !fields.isEmpty()
                    && methods.values().stream().anyMatch(method -> !method.isAccessor());
        }

        String names() {
            return String.join(
                    ", ",
                    methods.values().stream().map(MethodModel::name).distinct().sorted().toList());
        }

        private static boolean shares(Set<String> some, Set<String> others) {
            return some.stream().anyMatch(others::contains);
        }
    }
}
