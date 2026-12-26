package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.architectanalyst.bytecode.ProjectReader;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

/** Agente de fin de sprint: mide la arquitectura de un proyecto. */
public final class ArchitectAnalyst {

    private final ArchitectAnalystConfig config;
    private final List<ArchitectureMetric> metrics;

    /** Crea el agente con las métricas registradas en el classpath. */
    public ArchitectAnalyst(ArchitectAnalystConfig config) {
        this.config = config;
        this.metrics =
                ServiceLoader.load(ArchitectureMetric.class).stream()
                        .map(ServiceLoader.Provider::get)
                        .toList();
    }

    /** Identificadores de todas las métricas disponibles. */
    public List<String> availableChecks() {
        return metrics.stream().map(ArchitectureMetric::id).toList();
    }

    /**
     * Mide el proyecto al que pertenecen los archivos.
     *
     * <p>Si falta compilar algo no mide nada: con una parte del proyecto, todas las métricas darían
     * otro valor.
     */
    public ArchitectureReport run(List<Path> files) {
        long start = System.nanoTime();
        ProjectReader.Result read = ProjectReader.read(files);
        List<AnalysisFailure> failures = new ArrayList<>(read.failures());
        List<MetricResult> results = new ArrayList<>();
        List<String> executed = new ArrayList<>();
        if (failures.isEmpty()) {
            for (ArchitectureMetric metric : metrics) {
                if (!config.isEnabled(metric.id())) {
                    continue;
                }
                executed.add(metric.id());
                try {
                    results.addAll(metric.measure(read.project(), config));
                } catch (RuntimeException e) {
                    failures.add(
                            new AnalysisFailure(
                                    metric.id(), Optional.empty(), String.valueOf(e.getMessage())));
                }
            }
        }
        return new ArchitectureReport(
                files.size(),
                executed,
                results,
                failures,
                Optional.empty(),
                Duration.ofNanos(System.nanoTime() - start));
    }
}
