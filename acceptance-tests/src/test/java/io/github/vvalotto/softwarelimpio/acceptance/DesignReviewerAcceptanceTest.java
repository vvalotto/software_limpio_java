package io.github.vvalotto.softwarelimpio.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** DesignReviewer contra los defectos conocidos del proyecto de ejemplo. */
class DesignReviewerAcceptanceTest {

    private static final Path SOURCES = ExpectedDefectsCatalogTest.SAMPLE.resolve("src/main/java");

    @Test
    @DisplayName("Encuentra cada defecto de las verificaciones ya implementadas, y ninguno de más")
    void findsExactlyTheExpectedDefects() throws IOException {
        AnalysisReport report =
                new DesignReviewer(DesignReviewerConfig.defaults())
                        .run(SourceFiles.collect(List.of(SOURCES), List.of()));

        assertTrue(report.isComplete(), () -> report.failures().toString());
        assertEquals(
                Set.of("cbo", "lcom", "refused_bequest", "fat_interface", "concrete_dependency"),
                Set.copyOf(report.checksRun()));
        assertEquals(
                ExpectedDefectsCatalogTest.expected(
                        "designreviewer", Set.copyOf(report.checksRun())),
                report.findings().stream()
                        .map(finding -> finding.check() + " en " + finding.file().getFileName())
                        .collect(Collectors.toSet()));
    }
}
