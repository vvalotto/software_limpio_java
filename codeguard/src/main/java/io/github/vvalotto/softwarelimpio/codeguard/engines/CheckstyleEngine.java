package io.github.vvalotto.softwarelimpio.codeguard.engines;

import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.TreeWalker;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;

import io.github.vvalotto.softwarelimpio.codeguard.CheckEngine;
import io.github.vvalotto.softwarelimpio.codeguard.CheckInfo;
import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.codeguard.EngineResult;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import org.xml.sax.InputSource;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/** Verificaciones de estilo y de Javadoc con Checkstyle. */
public final class CheckstyleEngine implements CheckEngine {

    private static final String STYLE = "style";
    private static final String JAVADOC = "javadoc";
    private static final String JAVADOC_PACKAGE = ".checks.javadoc.";
    private static final Set<String> UNREADABLE_FILE_KEYS =
            Set.of(TreeWalker.PARSE_EXCEPTION_MSG, Checker.EXCEPTION_MSG);

    @Override
    public String name() {
        return "Checkstyle";
    }

    @Override
    public List<CheckInfo> checks() {
        return List.of(new CheckInfo(STYLE, 2), new CheckInfo(JAVADOC, 3));
    }

    @Override
    public EngineResult analyze(List<Path> files, Set<String> checks, CodeGuardConfig config) {
        Properties properties = new Properties();
        properties.setProperty("max.line.length", String.valueOf(config.maxLineLength()));
        Collector collector = new Collector();
        Checker checker = new Checker();
        try {
            checker.setModuleClassLoader(Checker.class.getClassLoader());
            checker.configure(
                    ConfigurationLoader.loadConfiguration(
                            new InputSource(
                                    CheckstyleEngine.class.getResourceAsStream("checkstyle.xml")),
                            new PropertiesExpander(properties),
                            ConfigurationLoader.IgnoredModulesOptions.OMIT));
            checker.addListener(collector);
            checker.process(files.stream().map(Path::toFile).toList());
        } catch (CheckstyleException e) {
            throw new IllegalStateException("Checkstyle no pudo ejecutarse: " + e.getMessage(), e);
        } finally {
            checker.destroy();
        }
        return new EngineResult(
                collector.findings.stream()
                        .filter(finding -> checks.contains(finding.check()))
                        .toList(),
                collector.failures);
    }

    private static final class Collector implements AuditListener {

        private final List<Finding> findings = new ArrayList<>();
        private final List<AnalysisFailure> failures = new ArrayList<>();

        @Override
        public void addError(AuditEvent event) {
            Path file = new File(event.getFileName()).toPath();
            if (UNREADABLE_FILE_KEYS.contains(event.getViolation().getKey())) {
                failures.add(
                        new AnalysisFailure(
                                "Checkstyle", Optional.of(file), "No se pudo leer el archivo"));
            } else {
                findings.add(
                        new Finding(
                                checkOf(event),
                                Severity.WARNING,
                                event.getMessage(),
                                file,
                                event.getLine()));
            }
        }

        private static String checkOf(AuditEvent event) {
            return event.getSourceName().contains(JAVADOC_PACKAGE) ? JAVADOC : STYLE;
        }

        @Override
        public void addException(AuditEvent event, Throwable throwable) {
            failures.add(
                    new AnalysisFailure(
                            "Checkstyle",
                            Optional.of(Path.of(event.getFileName())),
                            String.valueOf(throwable.getMessage())));
        }

        @Override
        public void auditStarted(AuditEvent event) {
            // Solo interesan los hallazgos.
        }

        @Override
        public void auditFinished(AuditEvent event) {
            // Solo interesan los hallazgos.
        }

        @Override
        public void fileStarted(AuditEvent event) {
            // Solo interesan los hallazgos.
        }

        @Override
        public void fileFinished(AuditEvent event) {
            // Solo interesan los hallazgos.
        }
    }
}
