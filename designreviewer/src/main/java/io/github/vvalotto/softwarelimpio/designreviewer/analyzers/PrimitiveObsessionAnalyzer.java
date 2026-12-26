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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Métodos públicos que reciben varios valores del mismo tipo básico, fáciles de intercambiar por
 * error, o un mapa sin estructura.
 *
 * <p>No cuentan los constructores, los métodos de fábrica ni los que redefinen a otro.
 */
public final class PrimitiveObsessionAnalyzer implements DesignAnalyzer {

    private static final Map<String, String> BASIC_TYPES =
            Map.ofEntries(
                    Map.entry("String", "String"),
                    Map.entry("Integer", "int"),
                    Map.entry("Long", "long"),
                    Map.entry("Short", "short"),
                    Map.entry("Byte", "byte"),
                    Map.entry("Double", "double"),
                    Map.entry("Float", "float"),
                    Map.entry("Boolean", "boolean"),
                    Map.entry("Character", "char"));
    private static final Pattern OPEN_MAP =
            Pattern.compile("(\\w*\\.)*\\w*Map<String,(Object|\\?)>");
    private static final double EFFORT_FOR_VALUES = 1;
    private static final double EFFORT_FOR_MAP = 0.5;

    @Override
    public String id() {
        return "primitive_obsession";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int min = config.limit(Limit.MIN_PRIMITIVE_PARAMS);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            for (MethodModel method : type.methods()) {
                if (method.isPublic() && !method.isOverride() && !isFactory(type, method)) {
                    findings.addAll(repeatedTypes(type, method, min));
                    findings.addAll(openMaps(type, method));
                }
            }
        }
        return findings;
    }

    private static boolean isFactory(TypeModel type, MethodModel method) {
        return method.isStatic() && method.returnType().equals(type.name());
    }

    private List<Finding> repeatedTypes(TypeModel type, MethodModel method, int min) {
        Map<String, List<String>> byType =
                method.parameters().stream()
                        .filter(parameter -> !parameter.isVarargs() && isBasic(parameter.type()))
                        .collect(
                                Collectors.groupingBy(
                                        parameter -> unboxed(parameter.type()),
                                        TreeMap::new,
                                        Collectors.mapping(
                                                ParameterModel::name, Collectors.toList())));
        return byType.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= min)
                .map(entry ->
                        at(type, method)
                                .measured(entry.getValue().size(), min)
                                .suggest(
                                        "Conviene darles un tipo propio, que además los valide.",
                                        EFFORT_FOR_VALUES)
                                .say(
                                        ("'%s' recibe %d valores de tipo %s, que se pueden"
                                                        + " intercambiar por error: %s.")
                                                .formatted(
                                                        Names.of(type, method),
                                                        entry.getValue().size(),
                                                        entry.getKey(),
                                                        String.join(", ", entry.getValue()))))
                .toList();
    }

    private List<Finding> openMaps(TypeModel type, MethodModel method) {
        return method.parameters().stream()
                .filter(parameter -> OPEN_MAP.matcher(parameter.declaredType()).matches())
                .map(parameter ->
                        at(type, method)
                                .measured(1, 0)
                                .suggest(
                                        "Conviene reemplazarlo por un record con campos"
                                            + " explícitos.",
                                        EFFORT_FOR_MAP)
                                .say(
                                        "'%s' recibe un mapa sin estructura en '%s'."
                                                .formatted(
                                                        Names.of(type, method), parameter.name())))
                .toList();
    }

    private DesignFinding at(TypeModel type, MethodModel method) {
        return DesignFinding.of(id(), type)
                .at(method)
                .breaks(SolidPrinciple.S, "PrimitiveObsession");
    }

    private static boolean isBasic(String type) {
        return BASIC_TYPES.containsKey(type) || BASIC_TYPES.containsValue(type);
    }

    private static String unboxed(String type) {
        return BASIC_TYPES.getOrDefault(type, type);
    }
}
