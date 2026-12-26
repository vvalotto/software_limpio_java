package io.github.vvalotto.softwarelimpio.designreviewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class DesignReviewerTest {

    @TempDir private Path root;

    @Test
    void couplingCountsOnlyClassesOfTheProject() throws IOException {
        StringBuilder fields = new StringBuilder();
        for (int i = 0; i < 11; i++) {
            write("b/B" + i + ".java", "package b; public class B" + i + " {}");
            fields.append("B%d b%d; ".formatted(i, i));
        }
        write(
                "a/A.java",
                """
                package a;
                import b.*;
                import java.util.List;
                import org.framework.Ajena;
                @Marca
                class A {
                    %s
                    Ajena ajena;
                    List<B1> otraVez;
                    static class Interna { A a; }
                }
                """
                        .formatted(fields));

        Finding finding = only("cbo");

        assertEquals(11, finding.details().get("current_value"));
        assertEquals(Severity.CRITICAL, finding.severity());
        assertTrue(finding.message().contains(": B0, B1, B10, B2, "), finding::message);
    }

    @Test
    void cohesionFollowsCallsAndSkipsAccessorsAndObjectMethods() throws IOException {
        write(
                "Unida.java",
                """
                class Unida {
                    private int a;
                    private int b;
                    private int c;
                    void usaA() { a++; ayuda(); }
                    private void ayuda() { b++; }
                    void usaB() { this.b--; }
                    int getC() { return c; }
                    void setC(int c) { this.c = c; }
                    @Override public String toString() { return "" + a + b + c; }
                }
                """);
        write(
                "Partida.java",
                """
                class Partida {
                    private int a;
                    private int b;
                    void usaA() { a++; }
                    void usaB() { b++; }
                    @Override public String toString() { return "" + a + b; }
                }
                """);

        assertTrue(only("lcom").message().endsWith("usaA | usaB."));
    }

    @Test
    void anOverridingMethodThatDoesNothingBreaksTheInheritedPromise() throws IOException {
        write(
                "p/Base.java",
                """
                package p;
                public abstract class Base {
                    void real(String a) { a.trim(); }
                    void vacio() {}
                    abstract void pendiente();
                }
                """);
        write("p/Media.java", "package p;\nclass Media extends Base {\n void pendiente() {} }\n");
        write(
                "q/Hija.java",
                """
                package q;
                import p.Media;
                class Hija extends Media {
                    void vacio() {}
                    void real(int otra) {}
                    @Override
                    void real(String a) { throw new UnsupportedOperationException(); }
                }
                """);

        Finding finding = only("refused_bequest");

        assertEquals(7, finding.line());
        assertTrue(finding.message().contains("'real' que hereda de 'Base'"), finding::message);
    }

    @Test
    void interfacesCountOnlyWhatTheyForceToImplement() throws IOException {
        write("Justa.java", "interface Justa {" + abstractMethods(5) + " default void d() {} }");
        write("Gorda.java", "interface Gorda {" + abstractMethods(6) + "}");
        write("Enorme.java", "interface Enorme {" + abstractMethods(11) + "}");

        List<Finding> findings = run("fat_interface").findings();

        assertEquals(
                List.of(Severity.CRITICAL, Severity.WARNING),
                findings.stream().map(Finding::severity).toList());
    }

    @Test
    void creatingValuesOrStandardObjectsIsNotADependency() throws IOException {
        write("Punto.java", "record Punto(int x) {}");
        write(
                "Bien.java",
                """
                class Bien {
                    private final Uno uno = new Uno();
                    private final Dos dos;
                    private final Punto punto = new Punto(1);
                    private final Object lista = new java.util.ArrayList<String>();
                    Bien() { dos = new Dos(); }
                }
                """);
        write(
                "Mal.java",
                """
                class Mal {
                    private final Uno uno = new Uno();
                    private final Dos dos;
                    private final Tres tres;
                    Mal() { dos = new Dos(); this.tres = new Tres(); }
                }
                """);

        assertEquals("Mal", only("concrete_dependency").details().get("class"));
    }

    @Test
    void sizeChecksDoNotCountWhatOnlyExposesData() throws IOException {
        write("Datos.java", "public class Datos {" + getters(51) + "}");
        write("Todo.java", "public class Todo {" + publicMethods(51) + "}");
        write("Larga.java", "class Larga {" + "\n".repeat(500) + "}");

        assertEquals("Todo", only("wmc").details().get("class"));
        assertEquals(
                Set.of("Larga", "Todo"),
                run("god_object").findings().stream()
                        .map(finding -> finding.details().get("class"))
                        .collect(Collectors.toSet()));
    }

    @Test
    void methodLinesGoFromTheSignatureToTheEnd() throws IOException {
        write("Justo.java", "class Justo {\n@Deprecated\nvoid m() {" + "\n".repeat(29) + "}\n}");
        write("Largo.java", "class Largo {\nLargo() {" + "\n".repeat(30) + "}\n}");

        assertEquals(31, only("long_method").details().get("current_value"));
    }

    @Test
    void recordsOverridesAndVarargsAreNotLongParameterLists() throws IOException {
        String six = "(int a, long b, char c, byte d, short e, float f)";
        write("Datos.java", "record Datos" + six + " {}");
        write("Hija.java", "class Hija extends Ajena { @Override void m" + six + " {} }");
        write("Var.java", "class Var { void m(int a, int b, int c, int d, int e, int... f) {} }");
        write("Mal.java", "class Mal { Mal" + six + " {} }");

        assertEquals("Mal", only("long_parameter_list").details().get("class"));
    }

    @Test
    void depthCountsOnlyAncestorsOfTheProject() throws IOException {
        write("C0.java", "class C0 extends Framework {}");
        for (int i = 1; i <= 6; i++) {
            write("C" + i + ".java", "class C" + i + " extends C" + (i - 1) + " {}");
        }

        assertEquals("C6", only("dit").details().get("class"));
    }

    @Test
    void envyNeedsAProjectClassThatIsUsedMoreThanTheOwn() throws IOException {
        write("Otro.java", "class Otro { int x; int y() { return 1; } }");
        write(
                "Uso.java",
                """
                class Uso {
                    int p;
                    int envidia(Otro o) { return o.x + o.y() + o.x; }
                    int parejo(Otro o) { return o.x + o.y() + o.x + p + p + propio(); }
                    int texto(String s) { return s.length() + s.length() + s.length(); }
                    int propio() { return p; }
                }
                """);

        assertTrue(only("feature_envy").message().startsWith("'Uso.envidia' usa 3 veces"));
    }

    @Test
    void clumpsReportTheLargestGroupOnce() throws IOException {
        write(
                "Agenda.java",
                """
                class Agenda {
                    void uno(int a, int b, int c, int d) {}
                    void dos(int d, int c, int b, int a, String otro) {}
                    void variante(String x, String y, String z) {}
                    void variante(String x, String y, String z, int mas) {}
                    void otrosTipos(long a, long b, long c) {}
                }
                """);

        assertTrue(only("data_clumps").message().contains("'int a, int b, int c, int d'"));
    }

    @Test
    void primitiveObsessionSkipsFactoriesAndPrivateMethods() throws IOException {
        write(
                "Uso.java",
                """
                import java.util.Map;
                public class Uso {
                    public Uso(int a, int b, int c) {}
                    public static Uso de(int a, int b, int c) { return new Uso(a, b, c); }
                    void interno(int a, int b, int c) {}
                    public void mezcla(int a, Integer b, int c) {}
                    public void abierto(Map<String, Object> datos) {}
                    public void cerrado(Map<String, Integer> datos) {}
                }
                """);

        assertEquals(
                List.of(6, 7),
                run("primitive_obsession").findings().stream().map(Finding::line).toList());
    }

    @Test
    void fanOutCountsPackagesNotClasses() throws IOException {
        write(
                "Bien.java",
                """
                import static a.b.Clase.metodo;
                import a.b.Otra;
                import a.b.Otra.Interna;
                import c.*;
                class Bien {}
                """);
        StringBuilder imports = new StringBuilder();
        for (int i = 0; i < 11; i++) {
            imports.append("import p").append(i).append(".X").append(i).append(";\n");
        }
        write("Mal.java", imports + "class Mal {} class Segunda {}");

        assertEquals("Mal", only("fan_out").details().get("class"));
        assertEquals(11, only("fan_out").details().get("current_value"));
    }

    @Test
    void cyclesAreReportedOnBothSidesExceptBetweenAnInterfaceAndItsImplementations()
            throws IOException {
        write("p/A.java", "package p; class A { B b; }");
        write("p/B.java", "package p; class B { void m() { new A(); } C c; }");
        write("p/C.java", "package p; class C { }");
        write("p/S.java", "package p; sealed interface S permits T {}");
        write("p/T.java", "package p; final class T implements S {}");
        write("p/I.java", "package p; interface I { static I de() { return new J(); } }");
        write("p/J.java", "package p; class J implements I {}");

        assertEquals(
                List.of("'A' y 'B' dependen una de la otra.", "'B' y 'A' dependen una de la otra."),
                run("circular_dependencies").findings().stream().map(Finding::message).toList());
    }

    @Test
    void demeterFollowsProjectTypesOnly() throws IOException {
        write("Calle.java", "record Calle(String nombre) {}");
        write("Casa.java", "class Casa extends Base { private Calle calle; }");
        write(
                "Base.java",
                "class Base { Calle getCalle() { return null; } Constructor de() { return null; }"
                        + " }");
        write(
                "Constructor.java",
                "class Constructor { Constructor con(int x) { return this; } Casa hacer() {} }");
        write(
                "Uso.java",
                """
                class Uso {
                    private Casa casa;
                    String mal() { return casa.getCalle().nombre().trim(); }
                    String malConThis() { return this.casa.getCalle().nombre(); }
                    Object bien(Constructor c, Calle calle, java.util.List<Casa> casas) {
                        calle.nombre().trim().toLowerCase();
                        casas.stream().filter(x -> true).findFirst().get();
                        casa.de().con(1).hacer();
                        return c.con(1).con(2).hacer();
                    }
                }
                """);

        assertEquals(
                List.of(3, 4),
                run("law_of_demeter").findings().stream().map(Finding::line).toList());
    }

    @Test
    void anUnreadableFileOrAFailedCheckLeavesTheAnalysisIncomplete() throws IOException {
        write("Roto.java", "class Roto {{{");
        assertFalse(run("cbo").isComplete());

        DesignAnalyzer broken =
                new DesignAnalyzer() {
                    @Override
                    public String id() {
                        return "rota";
                    }

                    @Override
                    public List<Finding> analyze(
                            io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel
                                    project,
                            DesignReviewerConfig config) {
                        throw new IllegalStateException("se rompió");
                    }
                };
        AnalysisReport report =
                new DesignReviewer(DesignReviewerConfig.defaults(), List.of(broken)).run(List.of());
        assertEquals("se rompió", report.failures().get(0).message());
    }

    private Finding only(String check) throws IOException {
        List<Finding> findings = run(check).findings();
        assertEquals(1, findings.size(), findings::toString);
        return findings.get(0);
    }

    private AnalysisReport run(String check) throws IOException {
        DesignReviewerConfig defaults = DesignReviewerConfig.defaults();
        Map<String, Boolean> others = new java.util.HashMap<>();
        new DesignReviewer(defaults)
                .availableChecks()
                .forEach(id -> others.put(id, id.equals(check)));
        DesignReviewerConfig config =
                new DesignReviewerConfig(false, Map.of(), List.of(), others, Set.of());
        AnalysisReport report =
                new DesignReviewer(config).run(SourceFiles.collect(List.of(root), List.of()));
        assertEquals(List.of(check), report.checksRun());
        return report;
    }

    private void write(String name, String content) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static String abstractMethods(int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append(" void m").append(i).append("();");
        }
        return text.toString();
    }

    private static String getters(int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append("int a%d; public int getA%d() { return a%d; }".formatted(i, i, i));
        }
        return text.toString();
    }

    private static String publicMethods(int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append("public void m%d() { hacer(); }".formatted(i));
        }
        return text.toString();
    }
}
