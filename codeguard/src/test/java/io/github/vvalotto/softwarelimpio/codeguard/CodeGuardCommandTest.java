package io.github.vvalotto.softwarelimpio.codeguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.stream.Collectors;
import java.util.stream.IntStream;

class CodeGuardCommandTest {

    @TempDir private Path root;

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @Test
    void warnsAboveTheMaximumComplexityButNotAtIt() throws IOException {
        write("softwarelimpio.toml", "[codeguard.checks]\ncognitive_complexity = false\n");
        write(
                "A.java",
                "class A {\n    int cuenta;\n\n"
                        + method("justo", 10)
                        + method("pasado", 11)
                        + method("grave", 21)
                        + "}\n");

        JsonNode results = json(root.toString()).get("results");

        assertEquals(2, results.size());
        assertEquals("complexity", results.get(0).get("check").asText());
        assertTrue(
                results.get(0)
                        .get("message")
                        .asText()
                        .contains("'pasado' tiene complejidad ciclomática 11"));
        assertEquals("warning", results.get(0).get("severity").asText());
        assertEquals("error", results.get(1).get("severity").asText());
    }

    @Test
    void usesTheConfigurationOfTheProject() throws IOException {
        write(
                "softwarelimpio.toml",
                "[codeguard]\n"
                        + "max_line_length = 40\n"
                        + "raro = 1\n"
                        + "[codeguard.checks]\n"
                        + "tipos = true\n");
        Path file = write("src/A.java", "class A {\n    // " + "x".repeat(50) + "\n}\n");

        JsonNode results = json(file.toString()).get("results");

        assertEquals(1, results.size());
        assertEquals("style", results.get(0).get("check").asText());
        assertEquals(2, results.get(0).get("line").asInt());
        assertTrue(err.toString().contains("'raro'"));
        assertTrue(err.toString().contains("'checks.tipos'"));
    }

    @Test
    void reportsUnreadableFilesAsIncompleteAndStillAnalyzesTheRest() throws IOException {
        write("Bien.java", "class Bien {\n    int Malo;\n}\n");
        write("Roto.java", "class Roto {{{\n");

        JsonNode json = json(root.toString());

        assertEquals(false, json.at("/summary/complete").asBoolean());
        assertEquals(2, json.get("failures").size());
        assertTrue(json.at("/failures/0/file").asText().endsWith("Roto.java"));
        assertEquals(1, json.get("results").size());
    }

    @Test
    void findingsNeverChangeTheExitCode() throws IOException {
        write("A.java", "class A {\n    int Malo;\n}\n");

        assertEquals(0, execute(root.toString()));
        assertTrue(out.toString().contains("1 advertencias"));
    }

    @Test
    void everyToolReportsThePathAsRequested() throws IOException {
        Path file =
                write(
                        "A.java",
                        "class A {\n    int Malo;\n    int cuenta;\n"
                                + method("largo", 11)
                                + "}\n");
        Path relative = Path.of("").toAbsolutePath().relativize(file);

        JsonNode results = json(relative.toString()).get("results");

        assertEquals(2, results.size());
        assertEquals(relative.toString(), results.get(0).get("file").asText());
        assertEquals(relative.toString(), results.get(1).get("file").asText());
    }

    @Test
    void theBaselineHidesOnlyWhatWasAlreadyThere() throws IOException {
        write("src/A.java", "class A {\n    int Viejo;\n}\n");
        assertEquals(0, execute("--update-baseline", root.toString()));
        assertTrue(Files.isRegularFile(root.resolve("codeguard-baseline.json")));
        out.getBuffer().setLength(0);

        write("src/A.java", "class A {\n    int limpio;\n    int Viejo;\n    int Nuevo;\n}\n");
        JsonNode json = json(root.resolve("src").toString());

        assertEquals(1, json.get("results").size());
        assertEquals(4, json.at("/results/0/line").asInt());
        assertEquals(1, json.at("/summary/known_issues").asInt());
    }

    @Test
    void doesNotSaveABaselineOfAnIncompleteAnalysis() throws IOException {
        write("Roto.java", "class Roto {{{\n");
        Path baseline = root.resolve("b.json");

        assertEquals(
                2,
                execute("--update-baseline", "--baseline", baseline.toString(), root.toString()));
        assertFalse(Files.exists(baseline));
    }

    @Test
    void acceptsAnEmptyFolder() {
        assertEquals(0, execute(root.toString()));
        assertTrue(out.toString().contains("0 archivos"));
    }

    @Test
    void invalidUseEndsWithCodeTwo() throws IOException {
        Path config = write("mala.toml", "[codeguard]\nmax_line_length = -1\n");

        assertEquals(2, execute(root.resolve("no-existe").toString()));
        assertEquals(2, execute("--config", config.toString(), root.toString()));
        assertEquals(2, execute("--config", root.resolve("nada.toml").toString(), root.toString()));
        assertEquals(2, execute("--baseline", config.toString(), root.toString()));
        assertEquals(
                2, execute("--baseline", root.resolve("nada.json").toString(), root.toString()));
        assertEquals(2, execute("--time-budget", "0", root.toString()));
        assertEquals(2, execute("--analysis-type", "otro", root.toString()));
    }

    private JsonNode json(String target) throws IOException {
        assertEquals(0, execute("--format", "json", target), err::toString);
        return new ObjectMapper().readTree(out.toString());
    }

    private int execute(String... args) {
        return CodeGuardCommand.commandLine()
                .setOut(new PrintWriter(out))
                .setErr(new PrintWriter(err))
                .execute(args);
    }

    private Path write(String name, String content) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content);
    }

    private static String method(String name, int complexity) {
        return IntStream.range(1, complexity)
                .mapToObj(i -> "        if (a == " + i + ") {\n            cuenta++;\n        }\n")
                .collect(Collectors.joining("", "    void " + name + "(int a) {\n", "    }\n"));
    }
}
