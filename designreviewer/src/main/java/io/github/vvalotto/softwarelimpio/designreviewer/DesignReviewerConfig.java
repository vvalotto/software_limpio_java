package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.ConfigSection;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Configuración de DesignReviewer, tomada de la sección {@code [designreviewer]}.
 *
 * @param blocks si los hallazgos críticos hacen fallar el comando
 * @param limits límites que cambian respecto de su valor por defecto
 * @param excludePatterns rutas que no se analizan
 * @param checks verificaciones activadas o desactivadas explícitamente
 * @param unknownKeys claves que no se reconocieron
 */
public record DesignReviewerConfig(
        boolean blocks,
        Map<Limit, Integer> limits,
        List<String> excludePatterns,
        Map<String, Boolean> checks,
        Set<String> unknownKeys) {

    public DesignReviewerConfig {
        limits = Map.copyOf(limits);
        excludePatterns = List.copyOf(excludePatterns);
        checks = Map.copyOf(checks);
        unknownKeys = Set.copyOf(unknownKeys);
    }

    /** Valores por defecto. */
    public static DesignReviewerConfig defaults() {
        return new DesignReviewerConfig(
                false,
                Map.of(),
                List.of("src/test", "target", "build", ".git", "generated-sources"),
                Map.of(),
                Set.of());
    }

    /** Lee la configuración de un archivo; lo que falte toma el valor por defecto. */
    public static DesignReviewerConfig load(Path file) throws IOException {
        ConfigSection section = ConfigSection.load(file, "designreviewer");
        Map<Limit, Integer> limits = new EnumMap<>(Limit.class);
        for (Limit limit : Limit.values()) {
            limits.put(limit, section.positiveInt(limit.key(), limit.defaultValue()));
        }
        return new DesignReviewerConfig(
                section.flag("block", defaults().blocks()),
                limits,
                section.strings("exclude_patterns", defaults().excludePatterns()),
                section.checks(),
                section.unknownKeys());
    }

    /** Valor de un límite. */
    public int limit(Limit limit) {
        return limits.getOrDefault(limit, limit.defaultValue());
    }

    /** Indica si una verificación está habilitada; por defecto lo están todas. */
    public boolean isEnabled(String check) {
        return checks.getOrDefault(check, true);
    }
}
