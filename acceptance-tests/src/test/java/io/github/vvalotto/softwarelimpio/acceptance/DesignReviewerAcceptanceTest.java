package io.github.vvalotto.softwarelimpio.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** DesignReviewer contra los defectos conocidos del proyecto de ejemplo. */
class DesignReviewerAcceptanceTest {

    private static final Path SOURCES = ExpectedDefectsCatalogTest.SAMPLE.resolve("src/main/java");

    /** Defectos reales que son consecuencia de otro del catálogo o de otro agente. */
    private static final Set<String> SIDE_EFFECTS =
            Set.of(
                    "wmc en AdministradorDeTodo.java",
                    "long_method en ClasificadorDeEdad.java",
                    "circular_dependencies en Consultorio.java",
                    "circular_dependencies en Factura.java",
                    "circular_dependencies en Reserva.java",
                    "law_of_demeter en AplicacionClinica.java");

    @Test
    @DisplayName("Encuentra cada defecto de diseño del catálogo y ninguno inesperado")
    void findsExactlyTheExpectedDefects() throws IOException {
        // SpotBugs necesita el ejemplo compilado; tiene su propia prueba.
        DesignReviewerConfig config =
                new DesignReviewerConfig(
                        false,
                        DesignReviewerConfig.load(
                                        ExpectedDefectsCatalogTest.SAMPLE.resolve(
                                                "softwarelimpio.toml"))
                                .limits(),
                        List.of(),
                        Map.of("spotbugs", false),
                        Set.of());
        AnalysisReport report =
                new DesignReviewer(config).run(SourceFiles.collect(List.of(SOURCES), List.of()));

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(
                ExpectedDefectsCatalogTest.plannedChecks("designreviewer"),
                Set.copyOf(report.checksRun()));
        Set<String> expected =
                new HashSet<>(
                        ExpectedDefectsCatalogTest.expected(
                                "designreviewer", Set.copyOf(report.checksRun())));
        expected.addAll(SIDE_EFFECTS);
        assertEquals(
                expected,
                report.findings().stream()
                        .map(finding -> finding.check() + " en " + finding.file().getFileName())
                        .collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("El código del propio proyecto no tiene hallazgos críticos")
    void theProjectHasNoCriticalFindings() throws IOException {
        DesignReviewerConfig config = DesignReviewerConfig.defaults();
        List<Path> modules =
                Stream.of("core", "codeguard", "designreviewer", "architectanalyst")
                        .map(module -> Path.of("..", module))
                        .toList();

        AnalysisReport report =
                new DesignReviewer(config)
                        .run(SourceFiles.collect(modules, config.excludePatterns()));

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(List.of(), report.withSeverity(Severity.CRITICAL));
    }
}
