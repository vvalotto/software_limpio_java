package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.ConfigSection;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Configuración de ArchitectAnalyst, tomada de la sección {@code [architectanalyst]}.
 *
 * @param thresholds límites que cambian respecto de su valor por defecto
 * @param layers capas y sus dependencias permitidas
 * @param roles paquetes con un rol particular
 * @param history archivo con las corridas anteriores
 * @param coverageReport reporte de JaCoCo, si no está en el lugar habitual
 * @param excludePatterns rutas que no se analizan
 * @param checks verificaciones activadas o desactivadas explícitamente
 * @param unknownKeys claves que no se reconocieron
 */
public record ArchitectAnalystConfig(
        Map<Threshold, Double> thresholds,
        Layers layers,
        LayerRoles roles,
        Path history,
        Optional<Path> coverageReport,
        List<String> excludePatterns,
        Map<String, Boolean> checks,
        Set<String> unknownKeys) {

    private static final String HISTORY = ".quality_control/architecture.jsonl";

    public ArchitectAnalystConfig {
        thresholds = Map.copyOf(thresholds);
        excludePatterns = List.copyOf(excludePatterns);
        checks = Map.copyOf(checks);
        unknownKeys = Set.copyOf(unknownKeys);
    }

    /** Valores por defecto. El historial queda en la carpeta actual. */
    public static ArchitectAnalystConfig defaults() {
        return new ArchitectAnalystConfig(
                Map.of(),
                new Layers(Map.of()),
                new LayerRoles(Map.of()),
                Path.of(HISTORY),
                Optional.empty(),
                List.of("src/test", "target", "build", ".git", "generated-sources"),
                Map.of(),
                Set.of());
    }

    /** Lee la configuración de un archivo; sus rutas son relativas a la carpeta que lo contiene. */
    public static ArchitectAnalystConfig load(Path file) throws IOException {
        ConfigSection section = ConfigSection.load(file, "architectanalyst");
        Map<Threshold, Double> thresholds = new EnumMap<>(Threshold.class);
        for (Threshold threshold : Threshold.values()) {
            thresholds.put(
                    threshold,
                    section.decimal(
                            threshold.key(), threshold.defaultValue(), threshold.highest()));
        }
        Path folder = file.toAbsolutePath().getParent();
        return new ArchitectAnalystConfig(
                thresholds,
                new Layers(section.textLists("layers")),
                new LayerRoles(section.texts("layer_roles")),
                folder.resolve(section.text("history_path").orElse(HISTORY)),
                section.text("coverage_report_path").map(folder::resolve),
                section.strings("exclude_patterns", defaults().excludePatterns()),
                section.checks(),
                section.unknownKeys());
    }

    /** Valor de un límite. */
    public double threshold(Threshold threshold) {
        return thresholds.getOrDefault(threshold, threshold.defaultValue());
    }

    /** Indica si una verificación está habilitada; por defecto lo están todas. */
    public boolean isEnabled(String check) {
        return checks.getOrDefault(check, true);
    }
}
