package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.ConfigSection;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Configuración de DesignReviewer, tomada de la sección {@code [designreviewer]}.
 *
 * <p>Los límites son los de la versión Python y todavía no están calibrados para Java.
 *
 * @param maxCbo clases de las que puede depender otra
 * @param maxLcom grupos de métodos sin relación que puede tener una clase
 * @param maxAbstractMethods métodos abstractos que puede declarar una interfaz
 * @param maxConcreteDependencies colaboradores que una clase puede crear al construirse
 * @param excludePatterns rutas que no se analizan
 * @param checks verificaciones activadas o desactivadas explícitamente
 * @param unknownKeys claves que no se reconocieron
 */
public record DesignReviewerConfig(
        int maxCbo,
        int maxLcom,
        int maxAbstractMethods,
        int maxConcreteDependencies,
        List<String> excludePatterns,
        Map<String, Boolean> checks,
        Set<String> unknownKeys) {

    public DesignReviewerConfig {
        excludePatterns = List.copyOf(excludePatterns);
        checks = Map.copyOf(checks);
        unknownKeys = Set.copyOf(unknownKeys);
    }

    /** Valores por defecto. */
    public static DesignReviewerConfig defaults() {
        return new DesignReviewerConfig(
                5,
                1,
                5,
                2,
                List.of("src/test", "target", "build", ".git", "generated-sources"),
                Map.of(),
                Set.of());
    }

    /** Lee la configuración de un archivo; lo que falte toma el valor por defecto. */
    public static DesignReviewerConfig load(Path file) throws IOException {
        ConfigSection section = ConfigSection.load(file, "designreviewer");
        DesignReviewerConfig defaults = defaults();
        return new DesignReviewerConfig(
                section.positiveInt("max_cbo", defaults.maxCbo()),
                section.positiveInt("max_lcom", defaults.maxLcom()),
                section.positiveInt("max_abstract_methods", defaults.maxAbstractMethods()),
                section.positiveInt(
                        "max_concrete_dependencies", defaults.maxConcreteDependencies()),
                section.strings("exclude_patterns", defaults.excludePatterns()),
                section.checks(),
                section.unknownKeys());
    }

    /** Indica si una verificación está habilitada; por defecto lo están todas. */
    public boolean isEnabled(String check) {
        return checks.getOrDefault(check, true);
    }
}
