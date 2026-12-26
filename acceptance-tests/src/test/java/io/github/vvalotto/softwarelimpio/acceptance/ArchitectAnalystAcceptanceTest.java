package io.github.vvalotto.softwarelimpio.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalyst;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureReport;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

/** ArchitectAnalyst contra los defectos conocidos del proyecto de ejemplo. */
class ArchitectAnalystAcceptanceTest {

    private static final String BASE = "com.ejemplo.clinica.";

    /** Lo que el catálogo no lista porque es consecuencia de otro defecto o de otro agente. */
    private static final Set<String> SIDE_EFFECTS =
            Set.of(
                    "distance en arquitectura.agenda",
                    "distance en arquitectura.facturacion",
                    "distance en arquitectura.infraestructura",
                    "instability en arquitectura.dominio",
                    "relational_cohesion en arquitectura.catalogo",
                    "relational_cohesion en codigo",
                    "relational_cohesion en diseno",
                    "god_package en diseno");

    private static final Set<String> INFORMATIVE = Set.of("coupling", "abstractness");

    @TempDir private Path root;

    @Test
    @DisplayName("Encuentra cada defecto de arquitectura del catálogo y ninguno inesperado")
    void findsExactlyTheExpectedDefects() throws IOException {
        compileSample();
        ArchitectAnalystConfig config =
                ArchitectAnalystConfig.load(
                        ExpectedDefectsCatalogTest.SAMPLE.resolve("softwarelimpio.toml"));

        ArchitectureReport report =
                new ArchitectAnalyst(config).run(SourceFiles.collect(List.of(root), List.of()));

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(
                ExpectedDefectsCatalogTest.plannedChecks("architectanalyst"),
                Set.copyOf(report.checksRun()));
        Set<String> expected = new TreeSet<>(SIDE_EFFECTS);
        for (ExpectedDefect defect : ExpectedDefectsCatalogTest.catalog()) {
            if (defect.agent().equals("architectanalyst")
                    && !INFORMATIVE.contains(defect.check())) {
                expected.add(defect.check() + " en " + module(defect));
            }
        }
        assertEquals(
                expected,
                report.results().stream()
                        .filter(result -> result.severity() != Severity.INFO)
                        .map(result -> result.check() + " en " + result.module().replace(BASE, ""))
                        .collect(Collectors.toCollection(TreeSet::new)));
        assertEquals(4, value(report, "Ca", "arquitectura.comun"));
        assertEquals(1, value(report, "A", "arquitectura.contratos"));
    }

    /** Las capas se informan por clase, la cobertura por proyecto y el resto por paquete. */
    private static String module(ExpectedDefect defect) {
        if (defect.check().equals("coverage")) {
            return MetricResult.PROJECT;
        }
        Path file = Path.of("src/main/java").relativize(Path.of(defect.file()));
        String type = file.toString().replace(".java", "").replaceAll("[/\\\\]", ".");
        String name = type.replace(BASE, "");
        if (defect.check().equals("layer_violations")) {
            return name;
        }
        // El catálogo ubica el ciclo en una de sus dos clases; el reporte, en el primer paquete.
        return name.substring(0, name.lastIndexOf('.'))
                .replace(
                        defect.check().equals("dependency_cycles") ? "facturacion" : "-", "agenda");
    }

    private static double value(ArchitectureReport report, String metric, String module) {
        return report.results().stream()
                .filter(result ->
                        result.metric().equals(metric) && result.module().equals(BASE + module))
                .findFirst()
                .orElseThrow()
                .value()
                .orElseThrow();
    }

    /** Copia el ejemplo para no depender de que esté compilado. */
    private void compileSample() throws IOException {
        Path classes = Files.createDirectories(root.resolve("target/classes"));
        List<String> arguments =
                new ArrayList<>(List.of("-proc:none", "-nowarn", "-d", classes.toString()));
        Path sources = Path.of("src", "main", "java");
        try (Stream<Path> files = Files.walk(ExpectedDefectsCatalogTest.SAMPLE.resolve(sources))) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Path copy =
                        root.resolve(ExpectedDefectsCatalogTest.SAMPLE.relativize(file).toString());
                Files.createDirectories(copy.getParent());
                Files.copy(file, copy);
                arguments.add(copy.toString());
            }
        }
        assertEquals(
                0,
                ToolProvider.getSystemJavaCompiler()
                        .run(null, null, null, arguments.toArray(String[]::new)));
        Path report = root.resolve("target/site/jacoco/jacoco.xml");
        Files.createDirectories(report.getParent());
        Files.writeString(
                report,
                "<report name=\"clinica\"><counter type=\"LINE\" missed=\"96\" covered=\"4\"/>"
                        + "</report>");
    }
}
