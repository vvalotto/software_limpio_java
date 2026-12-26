package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.ConfigSection;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        ConfigSection section = ConfigSection.load(file, "codeguard");
        CodeGuardConfig defaults = defaults();
        return new CodeGuardConfig(
                section.positiveInt(
                        "max_cyclomatic_complexity", defaults.maxCyclomaticComplexity()),
                section.positiveInt("max_cognitive_complexity", defaults.maxCognitiveComplexity()),
                section.positiveInt("max_line_length", defaults.maxLineLength()),
                section.strings("exclude_patterns", defaults.excludePatterns()),
                section.strings("spelling_ignore_words", defaults.spellingIgnoreWords()),
                section.checks(),
                section.unknownKeys());
    }

    /** Indica si una verificación está habilitada, sea por la configuración o por defecto. */
    public boolean isEnabled(CheckInfo check) {
        return checks.getOrDefault(check.id(), check.enabledByDefault());
    }
}
