package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.source.SourceReader;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

/** Agente de pull request: revisa el diseño de un proyecto. */
public final class DesignReviewer {

    private final DesignReviewerConfig config;
    private final List<DesignAnalyzer> analyzers;

    /** Crea el agente con las verificaciones registradas en el classpath. */
    public DesignReviewer(DesignReviewerConfig config) {
        this(
                config,
                ServiceLoader.load(DesignAnalyzer.class).stream()
                        .map(ServiceLoader.Provider::get)
                        .toList());
    }

    /** Crea el agente con verificaciones determinadas. */
    public DesignReviewer(DesignReviewerConfig config, List<DesignAnalyzer> analyzers) {
        this.config = config;
        this.analyzers = List.copyOf(analyzers);
    }

    /** Identificadores de todas las verificaciones disponibles. */
    public List<String> availableChecks() {
        return analyzers.stream().map(DesignAnalyzer::id).toList();
    }

    /**
     * Analiza los archivos.
     *
     * <p>Una verificación que falla no detiene a las demás, pero deja el análisis incompleto.
     */
    public AnalysisReport run(List<Path> files) {
        long start = System.nanoTime();
        SourceReader.Result source = SourceReader.read(files);
        List<AnalysisFailure> failures = new ArrayList<>(source.failures());
        List<Finding> findings = new ArrayList<>();
        List<String> executed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (DesignAnalyzer analyzer : analyzers) {
            if (!config.isEnabled(analyzer.id())) {
                skipped.add(analyzer.id());
                continue;
            }
            executed.add(analyzer.id());
            try {
                findings.addAll(analyzer.analyze(source.project(), config));
            } catch (RuntimeException e) {
                failures.add(
                        new AnalysisFailure(
                                analyzer.id(), Optional.empty(), String.valueOf(e.getMessage())));
            }
        }
        return new AnalysisReport(
                files.size(),
                executed,
                skipped,
                findings,
                0,
                failures,
                Duration.ofNanos(System.nanoTime() - start));
    }
}
