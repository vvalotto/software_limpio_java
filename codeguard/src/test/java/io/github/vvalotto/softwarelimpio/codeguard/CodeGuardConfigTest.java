package io.github.vvalotto.softwarelimpio.codeguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.ConfigFile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

class CodeGuardConfigTest {

    @TempDir private Path root;

    @Test
    void readsEveryKeyAndReportsTheUnknownOnes() throws IOException {
        CodeGuardConfig config =
                load(
                        """
                        [codeguard]
                        max_cyclomatic_complexity = 7
                        max_cognitive_complexity = 8
                        max_line_length = 120
                        spelling_ignore_words = ["clases"]
                        exclude_patterns = ["vendor"]
                        max_pylint = 3
                        [codeguard.checks]
                        style = false
                        """);

        assertEquals(7, config.maxCyclomaticComplexity());
        assertEquals(8, config.maxCognitiveComplexity());
        assertEquals(List.of("clases"), config.spellingIgnoreWords());
        assertFalse(config.isEnabled(new CheckInfo("spelling", 5, false)));
        assertEquals(120, config.maxLineLength());
        assertEquals(List.of("vendor"), config.excludePatterns());
        assertFalse(config.isEnabled(new CheckInfo("style", 1)));
        assertTrue(config.isEnabled(new CheckInfo("complexity", 1)));
        assertEquals(Set.of("max_pylint"), config.unknownKeys());
    }

    @Test
    void usesDefaultsWhenTheSectionIsMissing() throws IOException {
        assertEquals(CodeGuardConfig.defaults(), load("[designreviewer]\nmax_cbo = 5\n"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "[codeguard]\nmax_line_length = 0",
                "[codeguard]\nmax_line_length = \"cien\"",
                "[codeguard]\nexclude_patterns = [1]",
                "[codeguard.checks]\nstyle = 1",
                "codeguard = 3",
                "[codeguard"
            })
    void rejectsInvalidValues(String toml) {
        assertThrows(ConfigException.class, () -> load(toml));
    }

    @Test
    void findsTheFileInAParentFolder() throws IOException {
        Path file = Files.writeString(root.resolve(ConfigFile.NAME), "");
        Path nested = Files.createDirectories(root.resolve("src/main"));

        assertEquals(Optional.of(file), ConfigFile.findFrom(nested));
    }

    private CodeGuardConfig load(String toml) throws IOException {
        return CodeGuardConfig.load(Files.writeString(root.resolve("config.toml"), toml));
    }
}
