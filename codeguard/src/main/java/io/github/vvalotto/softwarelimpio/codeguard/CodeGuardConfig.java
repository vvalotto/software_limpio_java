package io.github.vvalotto.softwarelimpio.codeguard;

import com.fasterxml.jackson.databind.JsonNode;

import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.ConfigFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Configuración de CodeGuard, tomada de la sección {@code [codeguard]}.
 *
 * @param maxCyclomaticComplexity complejidad máxima aceptada por método
 * @param maxCognitiveComplexity complejidad cognitiva máxima aceptada por método
 * @param maxLineLength largo máximo de línea
 * @param excludePatterns rutas que no se analizan
 * @param spellingIgnoreWords palabras que la revisión ortográfica acepta
 * @param checks verificaciones activadas o desactivadas explícitamente
 * @param unknownKeys claves que no se reconocieron
 */
public record CodeGuardConfig(
        int maxCyclomaticComplexity,
        int maxCognitiveComplexity,
        int maxLineLength,
        List<String> excludePatterns,
        List<String> spellingIgnoreWords,
        Map<String, Boolean> checks,
        Set<String> unknownKeys) {

    public CodeGuardConfig {
        excludePatterns = List.copyOf(excludePatterns);
        spellingIgnoreWords = List.copyOf(spellingIgnoreWords);
        checks = Map.copyOf(checks);
        unknownKeys = Set.copyOf(unknownKeys);
    }

    /** Valores por defecto. */
    public static CodeGuardConfig defaults() {
        return new CodeGuardConfig(
                10,
                15,
                100,
                List.of("target", "build", ".git", "generated-sources"),
                List.of(),
                Map.of(),
                Set.of());
    }

    /** Lee la configuración de un archivo; lo que falte toma el valor por defecto. */
    public static CodeGuardConfig load(Path file) throws IOException {
        JsonNode section = ConfigFile.readSection(file, "codeguard");
        CodeGuardConfig defaults = defaults();
        int complexity = defaults.maxCyclomaticComplexity();
        int cognitive = defaults.maxCognitiveComplexity();
        int lineLength = defaults.maxLineLength();
        List<String> exclude = defaults.excludePatterns();
        List<String> ignoreWords = defaults.spellingIgnoreWords();
        Map<String, Boolean> checks = new HashMap<>();
        Set<String> unknown = new TreeSet<>();

        for (Map.Entry<String, JsonNode> entry : section.properties()) {
            String key = entry.getKey();
            JsonNode value = entry.getValue();
            switch (key) {
                case "max_cyclomatic_complexity" -> complexity = positiveInt(key, value);
                case "max_cognitive_complexity" -> cognitive = positiveInt(key, value);
                case "max_line_length" -> lineLength = positiveInt(key, value);
                case "exclude_patterns" -> exclude = strings(key, value);
                case "spelling_ignore_words" -> ignoreWords = strings(key, value);
                case "checks" ->
                        value.properties()
                                .forEach(check ->
                                        checks.put(
                                                check.getKey(),
                                                bool(
                                                        "checks." + check.getKey(),
                                                        check.getValue())));
                default -> unknown.add(key);
            }
        }
        return new CodeGuardConfig(
                complexity, cognitive, lineLength, exclude, ignoreWords, checks, unknown);
    }

    /** Indica si una verificación está habilitada, sea por la configuración o por defecto. */
    public boolean isEnabled(CheckInfo check) {
        return checks.getOrDefault(check.id(), check.enabledByDefault());
    }

    private static int positiveInt(String key, JsonNode value) {
        if (!value.canConvertToInt() || !value.isIntegralNumber() || value.intValue() < 1) {
            throw invalid(key, "un entero mayor que cero", value);
        }
        return value.intValue();
    }

    private static boolean bool(String key, JsonNode value) {
        if (!value.isBoolean()) {
            throw invalid(key, "true o false", value);
        }
        return value.booleanValue();
    }

    private static List<String> strings(String key, JsonNode value) {
        if (!value.isArray() || !value.valueStream().allMatch(JsonNode::isTextual)) {
            throw invalid(key, "una lista de textos", value);
        }
        return value.valueStream().map(JsonNode::textValue).toList();
    }

    private static ConfigException invalid(String key, String expected, JsonNode value) {
        return new ConfigException(
                "[codeguard] " + key + " debe ser " + expected + ", pero es " + value);
    }
}
