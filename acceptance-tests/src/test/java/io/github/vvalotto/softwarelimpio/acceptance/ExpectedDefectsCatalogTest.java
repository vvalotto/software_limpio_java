package io.github.vvalotto.softwarelimpio.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Comprueba que el catálogo de defectos esté completo y apunte a código que existe. */
class ExpectedDefectsCatalogTest {

    static final Path SAMPLE = Path.of("..", "examples", "sample-project");

    private static final Map<String, Set<String>> PLANNED_CHECKS =
            Map.of(
                    "codeguard",
                            Set.of(
                                    "style",
                                    "complexity",
                                    "imports",
                                    "dead_code",
                                    "general_rules",
                                    "security",
                                    "cognitive_complexity",
                                    "spelling",
                                    "javadoc"),
                    "designreviewer",
                            Set.of(
                                    "wmc",
                                    "long_method",
                                    "long_parameter_list",
                                    "god_object",
                                    "dit",
                                    "feature_envy",
                                    "data_clumps",
                                    "primitive_obsession",
                                    "refused_bequest",
                                    "fat_interface",
                                    "concrete_dependency",
                                    "cbo",
                                    "fan_out",
                                    "circular_dependencies",
                                    "lcom",
                                    "law_of_demeter"),
                    "architectanalyst",
                            Set.of(
                                    "distance",
                                    "dependency_cycles",
                                    "layer_violations",
                                    "relational_cohesion",
                                    "god_package",
                                    "coupling",
                                    "instability",
                                    "abstractness",
                                    "coverage"));

    static Set<String> plannedChecks(String agent) {
        return PLANNED_CHECKS.get(agent);
    }

    /** Defectos de esas verificaciones, como {@code verificación en archivo}. */
    static Set<String> expected(String agent, Set<String> checks) throws IOException {
        return catalog().stream()
                .filter(defect -> defect.agent().equals(agent) && checks.contains(defect.check()))
                .map(defect -> defect.check() + " en " + Path.of(defect.file()).getFileName())
                .collect(java.util.stream.Collectors.toSet());
    }

    static List<ExpectedDefect> catalog() throws IOException {
        return Files.readAllLines(SAMPLE.resolve("defectos-esperados.csv")).stream()
                .skip(1)
                .filter(line -> !line.isBlank())
                .map(ExpectedDefect::parse)
                .toList();
    }

    @Test
    @DisplayName("Cada verificación del plan tiene al menos un defecto que encontrar")
    void everyPlannedCheckHasADefect() throws IOException {
        Map<String, Set<String>> covered =
                catalog().stream()
                        .collect(
                                Collectors.groupingBy(
                                        ExpectedDefect::agent,
                                        Collectors.mapping(
                                                ExpectedDefect::check, Collectors.toSet())));

        assertEquals(PLANNED_CHECKS, covered);
    }

    @ParameterizedTest
    @MethodSource("catalog")
    @DisplayName("Cada defecto apunta a un símbolo que existe en el ejemplo")
    void defectPointsToExistingCode(ExpectedDefect defect) throws IOException {
        Path target = SAMPLE.resolve(defect.file());

        assertTrue(Files.exists(target), () -> "No existe " + target);
        assertFalse(defect.reason().isBlank(), "Falta explicar el motivo");
        if (Files.isRegularFile(target)) {
            assertTrue(
                    Files.readString(target).contains(defect.symbol()),
                    () -> defect.symbol() + " no aparece en " + target);
        }
    }
}
