package io.github.vvalotto.softwarelimpio.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.vvalotto.softwarelimpio.codeguard.AnalysisType;
import io.github.vvalotto.softwarelimpio.codeguard.CodeGuard;
import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** CodeGuard contra los defectos conocidos del proyecto de ejemplo. */
class CodeGuardAcceptanceTest {

    private static final Path SOURCES = ExpectedDefectsCatalogTest.SAMPLE.resolve("src/main/java");

    @Test
    @DisplayName("Encuentra cada defecto de código, salvo los de ortografía, y ninguno de más")
    void findsExactlyTheExpectedDefects() throws IOException {
        CodeGuard codeGuard = new CodeGuard(CodeGuardConfig.defaults());
        List<Path> files = SourceFiles.collect(List.of(SOURCES), List.of());

        AnalysisReport report = codeGuard.run(files, AnalysisType.FULL, Optional.empty());

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(List.of("spelling"), report.checksSkipped());
        assertEquals(expected(Set.copyOf(report.checksRun())), found(report.findings()));
        assertEquals(
                ExpectedDefectsCatalogTest.plannedChecks("codeguard"), codeGuard.availableChecks());
    }

    @Test
    @DisplayName("Encuentra el defecto de ortografía cuando codespell está instalado")
    void findsTheSpellingDefect(@TempDir Path folder) throws IOException {
        assumeTrue(codespellIsInstalled(), "codespell no está instalado");
        CodeGuardConfig config =
                CodeGuardConfig.load(
                        Files.writeString(
                                folder.resolve("softwarelimpio.toml"),
                                """
                                [codeguard]
                                spelling_ignore_words = ["clases", "direccion", "varios"]
                                [codeguard.checks]
                                spelling = true
                                """));

        AnalysisReport report =
                new CodeGuard(config)
                        .run(
                                SourceFiles.collect(List.of(SOURCES), List.of()),
                                AnalysisType.FULL,
                                Optional.empty());

        assertEquals(
                expected(Set.of("spelling")),
                found(
                        report.findings().stream()
                                .filter(finding -> finding.check().equals("spelling"))
                                .toList()));
    }

    @Test
    @DisplayName("El código del propio proyecto no tiene hallazgos")
    void theProjectPassesItsOwnChecks() throws IOException {
        CodeGuardConfig config = CodeGuardConfig.defaults();
        List<Path> modules =
                Stream.of(
                                "core",
                                "codeguard",
                                "designreviewer",
                                "architectanalyst",
                                "acceptance-tests")
                        .map(module -> Path.of("..", module))
                        .toList();

        AnalysisReport report =
                new CodeGuard(config)
                        .run(
                                SourceFiles.collect(modules, config.excludePatterns()),
                                AnalysisType.FULL,
                                Optional.empty());

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(List.of(), report.findings());
    }

    private static boolean codespellIsInstalled() {
        try {
            new ProcessBuilder("codespell", "--version").start();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static Set<String> expected(Set<String> implemented) throws IOException {
        return ExpectedDefectsCatalogTest.catalog().stream()
                .filter(defect ->
                        defect.agent().equals("codeguard") && implemented.contains(defect.check()))
                .map(defect -> defect.check() + " en " + Path.of(defect.file()).getFileName())
                .collect(Collectors.toSet());
    }

    private static Set<String> found(List<Finding> findings) {
        return findings.stream()
                .map(finding -> finding.check() + " en " + finding.file().getFileName())
                .collect(Collectors.toSet());
    }
}
