package io.github.vvalotto.softwarelimpio.architectanalyst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

class ArchitectAnalystCommandTest {

    @TempDir private Path root;
    private TestProject project;
    private Path history;
    private String out;

    @BeforeEach
    void setUp() throws IOException {
        project = new TestProject(root);
        history = root.resolve(".quality_control/architecture.jsonl");
        project.write("softwarelimpio.toml", "");
        project.type("p.a", "A", "public class A { p.b.B b; }")
                .type("p.b", "B", "public class B {}")
                .type("p.c", "C", "class C {}")
                .compile();
        project.coverage(8, 2);
    }

    @Test
    void twoRunsShowWhatImprovedAndWhatDegraded() throws IOException {
        assertEquals(0, execute("--sprint-id", "sprint-1"));
        assertTrue(out.contains("No hay una corrida anterior"), out);

        // Aparece un ciclo, baja la distancia de p.b y también la cobertura.
        project.type("p.b", "B", "public class B { p.a.A a; }").compile();
        project.coverage(5, 5);
        assertEquals(0, execute("--sprint-id", "sprint-2"));

        assertTrue(out.contains("Cambios desde sprint-1 ("), out);
        assertTrue(out.contains("empeora  (proyecto): coverage de 80 a 50"), out);
        assertTrue(out.contains("empeora  (proyecto): DependencyCycles de 0 a 1"), out);
        assertTrue(out.contains("mejora   b: D de 1 a 0.50"), out);

        // Repetir el sprint sigue comparando con el anterior; volver atrás invierte el sentido.
        project.type("p.b", "B", "public class B {}").compile();
        project.coverage(9, 1);
        assertEquals(0, execute("--sprint-id", "sprint-2"));
        assertTrue(out.contains("Cambios desde sprint-1 ("), out);
        assertTrue(out.contains("mejora   (proyecto): coverage de 80 a 90"), out);
        assertFalse(out.contains("empeora"), out);
        assertEquals(3, Files.readAllLines(history).size());
    }

    @Test
    void jsonKeepsTheStructureOfThePythonVersion() throws IOException {
        execute();
        project.type("p.c", "C", "class C { p.b.B b; }").compile();

        assertEquals(0, execute("--format", "json"));

        JsonNode json = new ObjectMapper().readTree(out);
        assertEquals(List.of("summary", "results", "failures", "by_severity"), names(json));
        assertEquals(
                List.of(
                        "analyzer",
                        "metric",
                        "severity",
                        "message",
                        "module",
                        "value",
                        "threshold",
                        "previous_value",
                        "trend",
                        "trend_symbol"),
                names(json.at("/results/0")));
        assertFalse(json.at("/summary/should_block").asBoolean());
        assertTrue(json.at("/summary/trend_available").asBoolean());
        // Ca no tiene límite: que suba no es bueno ni malo.
        JsonNode afferent =
                json.get("results")
                        .valueStream()
                        .filter(result ->
                                result.get("metric").asText().equals("Ca")
                                        && result.get("module").asText().equals("p.b"))
                        .findFirst()
                        .orElseThrow();
        assertEquals("changed", afferent.get("trend").asText());
        assertEquals("↑", afferent.get("trend_symbol").asText());
        // El reporte de cobertura quedó viejo: no hay valor, y no se inventa una caída a cero.
        JsonNode coverage =
                json.get("results")
                        .valueStream()
                        .filter(result -> result.get("metric").asText().equals("coverage"))
                        .findFirst()
                        .orElseThrow();
        assertTrue(coverage.get("value").isNull());
        assertTrue(coverage.get("trend").isNull());
    }

    @Test
    void onlyCompleteRunsOverTheSameTargetsAreCompared() throws IOException {
        execute();
        assertEquals(0, run(root.resolve("src/main/java/p/a").toString()));
        assertTrue(out.contains("No hay una corrida anterior"), out);

        project.type("p.a", "Nueva", "class Nueva {}");
        assertEquals(3, execute());
        assertTrue(out.contains("ANÁLISIS INCOMPLETO"), out);
        assertEquals(2, Files.readAllLines(history).size());
    }

    @Test
    void invalidInputHasItsOwnExitCode() throws IOException {
        assertEquals(2, run(root.resolve("no-existe").toString()));

        project.write("softwarelimpio.toml", "[architectanalyst]\nmax_instability = 3");
        assertEquals(2, execute());

        project.write("softwarelimpio.toml", "");
        project.write(".quality_control/architecture.jsonl", "{roto\n");
        assertEquals(2, execute());
    }

    private int execute(String... args) {
        String[] all = java.util.Arrays.copyOf(args, args.length + 1);
        all[args.length] = root.toString();
        return run(all);
    }

    private int run(String... args) {
        StringWriter text = new StringWriter();
        int code =
                ArchitectAnalystCommand.commandLine()
                        .setOut(new PrintWriter(text))
                        .setErr(new PrintWriter(new StringWriter()))
                        .execute(args);
        out = text.toString();
        return code;
    }

    private static List<String> names(JsonNode node) {
        return node.propertyStream().map(Map.Entry::getKey).toList();
    }
}
