package io.github.vvalotto.softwarelimpio.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class BaselineTest {

    @TempDir private Path root;

    private Path source;
    private Path file;

    @BeforeEach
    void write() throws IOException {
        source = Files.writeString(root.resolve("A.java"), "uno\ndos\ndos\n");
        file = root.resolve("baseline.json");
    }

    @Test
    void survivesSavingAndMovedLines() throws IOException {
        Baseline.of(List.of(finding("m", 2)), file).save();
        Files.writeString(source, "nueva\nuno\n  dos\n");

        assertEquals(List.of(), Baseline.load(file).fresh(List.of(finding("m", 3))));
    }

    @Test
    void reportsRepeatedOrChangedFindings() {
        Baseline baseline = Baseline.of(List.of(finding("complejidad 12", 2)), file);
        Finding repeated = finding("complejidad 12", 3);
        Finding worse = finding("complejidad 14", 2);

        assertEquals(
                List.of(repeated, worse),
                baseline.fresh(List.of(finding("complejidad 12", 2), repeated, worse)));
    }

    @Test
    void rejectsAnotherFormat() throws IOException {
        Files.writeString(file, "{\"version\": 9, \"findings\": []}");

        assertThrows(ConfigException.class, () -> Baseline.load(file));
    }

    private Finding finding(String message, int line) {
        return new Finding("style", Severity.WARNING, message, source, line);
    }
}
