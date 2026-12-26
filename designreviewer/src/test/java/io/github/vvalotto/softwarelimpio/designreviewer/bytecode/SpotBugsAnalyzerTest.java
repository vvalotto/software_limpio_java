package io.github.vvalotto.softwarelimpio.designreviewer.bytecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.tools.ToolProvider;

class SpotBugsAnalyzerTest {

    private static final String CODE =
            """
            package a;
            import java.sql.*;
            public class Malo {
                public boolean igual(Integer x) { return x.equals("a"); }
                public ResultSet buscar(Connection c, String nombre) throws SQLException {
                    return c.createStatement().executeQuery("select '" + nombre + "'");
                }
            }
            """;

    @TempDir private Path root;

    private Path source;

    @BeforeEach
    void writeProject() throws IOException {
        source = root.resolve("src/main/java/a/Malo.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, CODE);
    }

    @Test
    void findsErrorsAndVulnerabilitiesInTheCompiledProject() throws IOException {
        compile();

        AnalysisReport report = run();

        assertTrue(report.isComplete(), () -> report.failures().toString());
        Map<Object, Finding> byType =
                report.findings().stream()
                        .collect(
                                Collectors.toMap(
                                        finding -> finding.details().get("smell_type"),
                                        finding -> finding));
        assertEquals(Severity.CRITICAL, byType.get("EC_UNRELATED_TYPES").severity());
        assertEquals(4, byType.get("EC_UNRELATED_TYPES").line());
        assertEquals(6, byType.get("SQL_INJECTION_JDBC").line());
        assertEquals(source, byType.get("SQL_INJECTION_JDBC").file());
    }

    @Test
    void withoutUpToDateClassesTheAnalysisIsIncomplete() throws IOException {
        assertFalse(run().isComplete());

        compile();
        Files.setLastModifiedTime(source, FileTime.from(Instant.now().plusSeconds(60)));

        assertTrue(run().failures().get(0).message().contains("al día de 'Malo'"));
    }

    private AnalysisReport run() {
        return new DesignReviewer(DesignReviewerConfig.defaults(), List.of(new SpotBugsAnalyzer()))
                .run(List.of(source));
    }

    private void compile() throws IOException {
        Path classes = Files.createDirectories(root.resolve("target/classes"));
        assertEquals(
                0,
                ToolProvider.getSystemJavaCompiler()
                        .run(null, null, null, "-g", "-d", classes.toString(), source.toString()));
    }
}
