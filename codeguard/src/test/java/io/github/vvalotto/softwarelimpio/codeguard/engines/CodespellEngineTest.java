package io.github.vvalotto.softwarelimpio.codeguard.engines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.core.Finding;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

class CodespellEngineTest {

    @Test
    void readsTheOutputAndIgnoresNotices() {
        List<Finding> findings =
                CodespellEngine.parse(
                        """
                        WARNING: aviso cualquiera
                        src/A.java:12: recieve ==> receive
                        """);

        assertEquals(1, findings.size());
        assertEquals(Path.of("src/A.java"), findings.get(0).file());
        assertEquals(12, findings.get(0).line());
        assertEquals(
                "'recieve' parece un error de ortografía. Sugerencia: receive.",
                findings.get(0).message());
    }

    @Test
    void saysHowToInstallItWhenItIsMissing() {
        CodespellEngine engine = new CodespellEngine("codespell-que-no-existe");
        List<Path> files = List.of(Path.of("A.java"));

        IllegalStateException error =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                engine.analyze(
                                        files, Set.of("spelling"), CodeGuardConfig.defaults()));

        assertTrue(error.getMessage().contains("pipx install codespell"));
    }
}
