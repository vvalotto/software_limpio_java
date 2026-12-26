package io.github.vvalotto.softwarelimpio.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class SourceFilesTest {

    @TempDir private Path root;

    @BeforeEach
    void createProject() throws IOException {
        for (String name :
                List.of(
                        "src/main/A.java",
                        "src/main/module-info.java",
                        "src/test/ATest.java",
                        "mod/target/B.java",
                        "src/main/targeting/C.java",
                        "src/main/notas.txt")) {
            Files.createDirectories(root.resolve(name).getParent());
            Files.writeString(root.resolve(name), "");
        }
    }

    @Test
    void excludesWholeSegmentsAtAnyDepth() throws IOException {
        assertEquals(
                List.of(root.resolve("src/main/A.java"), root.resolve("src/main/targeting/C.java")),
                SourceFiles.collect(List.of(root), List.of("target", "src/test")));
    }

    @Test
    void acceptsSingleFilesAndIgnoresDuplicates() throws IOException {
        Path file = root.resolve("src/main/A.java");

        assertEquals(List.of(file), SourceFiles.collect(List.of(file, file), List.of("target")));
    }

    @Test
    void excludesSingleFilesByTheirPathAsGiven() throws IOException {
        Path relative = Path.of("").toAbsolutePath().relativize(root.resolve("mod/target/B.java"));

        assertEquals(List.of(), SourceFiles.collect(List.of(relative), List.of("target")));
    }
}
