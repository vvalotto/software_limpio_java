package io.github.vvalotto.softwarelimpio.architectanalyst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

class ArchitectAnalystTest {

    @TempDir private Path root;
    private TestProject project;

    @BeforeEach
    void setUp() {
        project = new TestProject(root);
    }

    @Test
    void martinMetricsCountPackagesAndTopLevelTypes() throws IOException {
        project.type(
                        "p.base",
                        "Puerto",
                        "public interface Puerto { class Interna {} void m(java.util.List<?> l); }")
                .type("p.base", "Dato", "public class Dato { Puerto p; }")
                .type("p.uso", "Uno", "public class Uno { p.base.Dato d; p.base.Puerto q; }")
                .type("p.uso", "Dos", "class Dos { Runnable r = () -> new p.base.Dato(); }")
                .type("p.fin", "Main", "class Main { p.uso.Uno u; p.base.Dato[] d; }")
                .type("p.sola", "Sola", "class Sola {}");

        ArchitectureReport report = run("");

        assertEquals(
                Map.of("p.base", 2.0, "p.uso", 1.0, "p.fin", 0.0, "p.sola", 0.0),
                values(report, "Ca"));
        assertEquals(
                Map.of("p.base", 0.0, "p.uso", 1.0, "p.fin", 2.0, "p.sola", 0.0),
                values(report, "Ce"));
        assertEquals(
                Map.of("p.base", 0.5, "p.uso", 0.0, "p.fin", 0.0, "p.sola", 0.0),
                values(report, "A"));
        // Un paquete aislado no tiene inestabilidad ni distancia.
        assertEquals(Map.of("p.base", 0.0, "p.uso", 0.5, "p.fin", 1.0), values(report, "I"));
        assertEquals(Map.of("p.base", 0.5, "p.uso", 0.5, "p.fin", 0.0), values(report, "D"));
        assertEquals(Map.of("p.base", 1.0, "p.uso", 0.5), values(report, "H"));
    }

    @Test
    void valuesOnTheLimitAreAccepted() throws IOException {
        project.type("p.a", "A", "public class A {}")
                .type("p.b", "B", "public class B { p.a.A a; }")
                .type("p.c", "C", "class C { p.b.B b; }");

        assertEquals(Severity.CRITICAL, only(run(""), "D", "p.a").severity());
        assertEquals(
                Severity.WARNING, only(run("max_distance_critical = 1"), "D", "p.a").severity());
        assertEquals(Severity.INFO, only(run(""), "D", "p.b").severity());
        assertEquals(Severity.INFO, only(run("max_instability = 0.5"), "I", "p.b").severity());
        assertEquals(Severity.WARNING, only(run("max_instability = 0.4"), "I", "p.b").severity());
    }

    @Test
    void anUnusedPackageIsAllowedToBeUnstable() throws IOException {
        project.type("p.a", "A", "public class A {}").type("p.b", "B", "class B { p.a.A a; }");

        MetricResult result = only(run(""), "I", "p.b");

        assertEquals(1.0, result.value().getAsDouble());
        assertEquals(Severity.INFO, result.severity());
    }

    @Test
    void aLeafPackageIsExpectedToBeUnstable() throws IOException {
        project.type("p.cli", "Main", "public class Main { p.a.A a; }")
                .type("p.a", "A", "public class A {}");
        String roles = "[architectanalyst.layer_roles]\ncli = \"leaf\"\n\"p/a\" = \"leaf\"\n";

        ArchitectureReport report = run(roles);

        assertEquals(Severity.INFO, only(report, "I", "p.cli").severity());
        assertEquals(Severity.WARNING, only(report, "I", "p.a").severity());
        assertThrows(ConfigException.class, () -> run(roles.replace("leaf", "hoja")));
    }

    @Test
    void eachGroupOfPackagesInACycleIsReportedOnce() throws IOException {
        project.type("p.a", "A", "public class A { p.b.B b; }")
                .type("p.b", "B", "public class B { p.c.C c; }")
                .type("p.c", "C", "public class C { p.a.A a; }")
                .type("p.d", "D", "class D { p.a.A a; }")
                .type("p.x", "X", "public class X { p.y.Y y; }")
                .type("p.y", "Y", "public class Y { p.x.X x; }");

        ArchitectureReport report = run("");

        assertEquals(Map.of("p.a", 3.0, "p.x", 2.0), values(report, "DependencyCycle"));
        MetricResult cycle = only(report, "DependencyCycle", "p.a");
        assertEquals(Severity.CRITICAL, cycle.severity());
        assertTrue(
                cycle.message().endsWith("p.a.A usa p.b.B; p.b.B usa p.c.C; p.c.C usa p.a.A"),
                cycle::message);
        assertEquals(Map.of(MetricResult.PROJECT, 2.0), values(report, "DependencyCycles"));
    }

    @Test
    void layersOnlyDependOnTheDeclaredOnes() throws IOException {
        project.type("p.dominio.turnos", "Turno", "public class Turno { p.datos.Base b; }")
                .type("p.dominio", "Sala", "public class Sala { p.dominio.turnos.Turno t; }")
                .type("p.datos", "Base", "public class Base { p.otro.Libre l; }")
                .type("p.otro", "Libre", "public class Libre { }")
                .type("p.app", "App", "class App { p.dominio.Sala s; p.datos.Base b; }");
        String layers =
                "[architectanalyst.layers]\ndominio = []\ndatos = [\"dominio\"]\n"
                        + "app = [\"dominio\", \"datos\"]\n";

        ArchitectureReport report = run(layers);

        assertEquals(Map.of("p.dominio.turnos.Turno", 1.0), values(report, "LayerViolation"));
        assertEquals(
                1,
                report.withSeverity(Severity.CRITICAL).stream()
                        .filter(result -> result.check().equals("layer_violations"))
                        .count());
        assertEquals(Map.of(), values(run(""), "LayerViolations"));
        assertThrows(
                ConfigException.class, () -> run(layers.replace("app = [\"dom", "app = [\"d")));
    }

    @Test
    void aGodPackageHasTooManyTypesOrDependents() throws IOException {
        project.type("p.a", "A", "public class A {} class A2 {} class A3 {}")
                .type("p.b", "B", "class B { p.a.A a; }")
                .type("p.c", "C", "class C { p.a.A a; }");

        ArchitectureReport report = run("max_package_classes = 2\nmax_package_ca = 1");

        assertEquals(
                List.of("GodPackage.Ca", "GodPackage.Classes"),
                report.withSeverity(Severity.WARNING).stream()
                        .filter(result -> result.check().equals("god_package"))
                        .map(MetricResult::metric)
                        .toList());
    }

    @Test
    void coverageUsesTheTotalOfAnUpToDateReport() throws IOException {
        project.type("p.a", "A", "class A {}");
        MetricResult missing = coverage("");
        assertTrue(missing.value().isEmpty());
        assertEquals(Severity.WARNING, missing.severity());

        project.coverage(3, 1);
        assertEquals(75.0, coverage("").value().getAsDouble());
        assertEquals(Severity.WARNING, coverage("").severity());
        assertEquals(Severity.INFO, coverage("min_coverage = 75").severity());

        Path report = root.resolve("target/site/jacoco/jacoco.xml");
        Files.setLastModifiedTime(report, FileTime.from(Instant.EPOCH));
        assertTrue(coverage("").message().contains("es anterior a la última compilación"));

        project.write(
                "otro.xml", "<report><counter type=\"LINE\" missed=\"0\" covered=\"9\"/></report>");
        assertEquals(100.0, coverage("coverage_report_path = \"otro.xml\"").value().getAsDouble());
        project.write("otro.xml", "<report>");
        assertTrue(coverage("coverage_report_path = \"otro.xml\"").value().isEmpty());
    }

    @Test
    void withoutUpToDateClassesNothingIsMeasured() throws IOException {
        project.type("p.a", "A", "class A {}").type("p.a", "package-info", "").compile();
        assertTrue(analyze("").isComplete());

        project.type("p.a", "Nueva", "class Nueva {}");
        ArchitectureReport report = analyze("");

        assertFalse(report.isComplete());
        assertEquals(List.of(), report.results());
        assertTrue(report.failures().get(0).message().contains("Nueva.java"));
    }

    private MetricResult coverage(String config) throws IOException {
        if (!Files.exists(root.resolve("target/classes"))) {
            project.compile();
        }
        return only(analyze(config), "coverage", MetricResult.PROJECT);
    }

    private ArchitectureReport run(String config) throws IOException {
        project.compile();
        ArchitectureReport report = analyze(config);
        assertTrue(report.isComplete(), () -> report.failures().toString());
        return report;
    }

    private ArchitectureReport analyze(String config) throws IOException {
        project.write("softwarelimpio.toml", "[architectanalyst]\n" + config);
        ArchitectAnalystConfig loaded =
                ArchitectAnalystConfig.load(root.resolve("softwarelimpio.toml"));
        assertEquals(java.util.Set.of(), loaded.unknownKeys());
        return new ArchitectAnalyst(loaded)
                .run(SourceFiles.collect(List.of(root), loaded.excludePatterns()));
    }

    private static Map<String, Double> values(ArchitectureReport report, String metric) {
        return report.results().stream()
                .filter(result -> result.metric().equals(metric))
                .collect(
                        Collectors.toMap(
                                MetricResult::module, result -> result.value().getAsDouble()));
    }

    private static MetricResult only(ArchitectureReport report, String metric, String module) {
        return report.results().stream()
                .filter(result -> result.metric().equals(metric) && result.module().equals(module))
                .findFirst()
                .orElseThrow();
    }
}
