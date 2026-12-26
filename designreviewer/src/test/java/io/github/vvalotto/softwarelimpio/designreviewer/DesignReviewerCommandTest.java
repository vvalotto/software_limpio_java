package io.github.vvalotto.softwarelimpio.designreviewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class DesignReviewerCommandTest {

    private static final String SPLIT_CLASS =
            "class A { int a; int b; B1 b1; B2 b2; void x() { a++; } void y() { b++; } }"
                    + " class B1 {} class B2 {}";

    /** Estas pruebas no compilan lo que analizan. */
    private static final String SOURCE_ONLY = "[designreviewer.checks]\nspotbugs = false\n";

    @TempDir private Path root;

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @Test
    void jsonKeepsTheStructureOfThePythonVersion() throws IOException {
        write("softwarelimpio.toml", "[designreviewer]\nmax_cbo = 1\nraro = 1\n" + SOURCE_ONLY);
        write("src/A.java", SPLIT_CLASS);

        assertEquals(0, execute("--format", "json", root.toString()));

        JsonNode json = new ObjectMapper().readTree(out.toString());
        assertEquals(
                List.of(
                        "summary",
                        "results",
                        "failures",
                        "by_severity",
                        "by_module",
                        "by_solid_principle"),
                names(json));
        assertEquals(
                List.of(
                        "analyzer",
                        "severity",
                        "message",
                        "file",
                        "line",
                        "class",
                        "current_value",
                        "threshold",
                        "estimated_effort_hours",
                        "solid_principle",
                        "smell_type",
                        "suggestion"),
                names(json.at("/results/0")));
        assertEquals(1, json.at("/summary/blocking_issues").asInt());
        assertEquals(false, json.at("/summary/should_block").asBoolean());
        assertEquals(2.0, json.at("/summary/estimated_effort_hours/total").asDouble());
        assertEquals(2, json.at("/by_module/src~1A.java").size());
        assertTrue(err.toString().contains("[designreviewer] no reconoce la clave 'raro'"));
    }

    @Test
    void theBaselineHidesKnownFindings() throws IOException {
        write("softwarelimpio.toml", SOURCE_ONLY);
        write("src/A.java", SPLIT_CLASS);
        assertEquals(0, execute("--update-baseline", root.toString()));
        assertTrue(Files.isRegularFile(root.resolve("designreviewer-baseline.json")));

        assertEquals(0, execute(root.toString()));

        assertTrue(out.toString().contains("0 advertencias"));
    }

    @Test
    void anIncompleteAnalysisHasItsOwnExitCode() throws IOException {
        write("softwarelimpio.toml", SOURCE_ONLY);
        write("Roto.java", "class Roto {{{");

        assertEquals(3, execute(root.toString()));
        assertTrue(out.toString().contains("ANÁLISIS INCOMPLETO"));
        assertEquals(2, execute(root.resolve("no-existe").toString()));
    }

    @Test
    void blockingIsOptionalAndOnlyForNewCriticals() throws IOException {
        write("A.java", "class A { B b; }");
        write("B.java", "class B { A a; }");
        write("softwarelimpio.toml", SOURCE_ONLY);
        assertEquals(0, execute(root.toString()));
        assertTrue(out.toString().contains("Modo aviso"));

        write("softwarelimpio.toml", "[designreviewer]\nblock = true\n" + SOURCE_ONLY);
        assertEquals(1, execute(root.toString()));
        assertTrue(out.toString().contains("BLOQUEADO"));

        write("Roto.java", "class Roto {{{");
        assertEquals(3, execute(root.toString()));
        Files.delete(root.resolve("Roto.java"));

        assertEquals(0, execute("--update-baseline", root.toString()));
        assertEquals(0, execute(root.toString()));
    }

    @Test
    void jsonSaysWhetherItBlocks() throws IOException {
        write("A.java", "class A { B b; }");
        write("B.java", "class B { A a; }");
        write("softwarelimpio.toml", "[designreviewer]\nblock = true\n" + SOURCE_ONLY);

        assertEquals(1, execute("--format", "json", root.toString()));

        JsonNode json = new ObjectMapper().readTree(out.toString());
        assertEquals(true, json.at("/summary/should_block").asBoolean());
    }

    @Test
    void theScorecardGroupsFindingsByPrinciple() throws IOException {
        write("softwarelimpio.toml", SOURCE_ONLY);
        write(
                "Gorda.java",
                "interface Gorda { void a(); void b(); void c(); void d(); void e(); void f(); }");

        assertEquals(0, execute(root.toString()));

        String text = out.toString();
        assertTrue(text.contains("SOLID Scorecard"), text);
        assertTrue(
                text.lines().anyMatch(line -> line.matches("  I .* 1 \\(fat_interface\\)")), text);
        assertTrue(text.lines().anyMatch(line -> line.matches("  O .* no se verifica")), text);
        assertTrue(text.contains("Esfuerzo estimado: "), text);
    }

    private int execute(String... args) {
        return DesignReviewerCommand.commandLine()
                .setOut(new PrintWriter(out))
                .setErr(new PrintWriter(err))
                .execute(args);
    }

    private void write(String name, String content) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static List<String> names(JsonNode node) {
        return node.propertyStream().map(java.util.Map.Entry::getKey).toList();
    }
}
