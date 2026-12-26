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

class DesignReviewerTest {

    @TempDir private Path root;

    @Test
    void couplingIgnoresTheStandardLibraryAnnotationsAndItself() throws IOException {
        write(
                "a/A.java",
                """
                package a;
                import b.*;
                import java.util.List;
                @Marca
                class A extends B1 implements B2 {
                    List<B3> tres;
                    B4 cuatro(B5 cinco) { return null; }
                    Object seis() { A a = null; Interna i = null; return new B6(); }
                    static class Interna { B7 siete; }
                }
                """);

        Finding finding = only("cbo");

        assertEquals(6, finding.details().get("current_value"));
        assertEquals(Severity.CRITICAL, finding.severity());
        assertTrue(finding.message().endsWith("B1, B2, B3, B4, B5, B6."), finding::message);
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
                new DesignReviewerConfig(
                        defaults.maxCbo(),
                        defaults.maxLcom(),
                        defaults.maxAbstractMethods(),
                        defaults.maxConcreteDependencies(),
                        List.of(),
                        others,
                        Set.of());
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
}
