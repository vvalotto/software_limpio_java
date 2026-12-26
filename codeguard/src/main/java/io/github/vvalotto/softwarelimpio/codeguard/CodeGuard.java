package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Finding;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/** Agente de pre-commit: elige las verificaciones según el momento y junta los resultados. */
public final class CodeGuard {

    /** Límite de tiempo de pre-commit cuando no se indica otro. */
    public static final Duration PRE_COMMIT_BUDGET = Duration.ofSeconds(5);

    private static final int PRE_COMMIT_MAX_PRIORITY = 3;

    private final CodeGuardConfig config;
    private final List<CheckEngine> engines;

    /** Crea el agente con las herramientas registradas en el classpath. */
    public CodeGuard(CodeGuardConfig config) {
        this(
                config,
                ServiceLoader.load(CheckEngine.class).stream()
                        .map(ServiceLoader.Provider::get)
                        .toList());
    }

    /** Crea el agente con herramientas determinadas. */
    public CodeGuard(CodeGuardConfig config, List<CheckEngine> engines) {
        this.config = config;
        this.engines = List.copyOf(engines);
    }

    /** Identificadores de todas las verificaciones disponibles. */
    public Set<String> availableChecks() {
        return engines.stream()
                .flatMap(engine -> engine.checks().stream())
                .map(CheckInfo::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Analiza los archivos.
     *
     * <p>El límite de tiempo vale para la corrida completa. Cuando se agota, no se inician más
     * herramientas y sus verificaciones quedan informadas como omitidas; la que está en curso
     * termina.
     */
    public AnalysisReport run(List<Path> files, AnalysisType type, Optional<Duration> budget) {
        long start = System.nanoTime();
        Optional<Duration> limit =
                type == AnalysisType.PRE_COMMIT
                        ? budget.or(() -> Optional.of(PRE_COMMIT_BUDGET))
                        : budget;
        List<String> executed = new ArrayList<>();
        List<Finding> findings = new ArrayList<>();
        List<AnalysisFailure> failures = new ArrayList<>();

        for (Step step : plan(type)) {
            if (limit.isPresent() && elapsedSince(start).compareTo(limit.get()) >= 0) {
                break;
            }
            executed.addAll(step.checks());
            try {
                EngineResult result =
                        step.engine().analyze(files, Set.copyOf(step.checks()), config);
                findings.addAll(result.findings());
                failures.addAll(result.failures());
            } catch (RuntimeException e) {
                failures.add(
                        new AnalysisFailure(
                                step.engine().name(),
                                Optional.empty(),
                                String.valueOf(e.getMessage())));
            }
        }
        List<String> skipped =
                availableChecks().stream()
                        .filter(check -> !executed.contains(check))
                        .sorted()
                        .toList();
        UnaryOperator<Path> requested = toRequestedPath(files);
        return new AnalysisReport(
                files.size(),
                executed,
                skipped,
                findings.stream()
                        .map(finding -> finding.withFile(requested.apply(finding.file())))
                        .toList(),
                failures.stream()
                        .map(failure -> failure.withFile(failure.file().map(requested)))
                        .toList(),
                elapsedSince(start));
    }

    /** Cada herramienta informa las rutas a su manera; el reporte usa las que recibió. */
    private static UnaryOperator<Path> toRequestedPath(List<Path> files) {
        Map<Path, Path> requested =
                files.stream()
                        .collect(
                                Collectors.toMap(
                                        CodeGuard::absolute, Function.identity(), (a, b) -> a));
        return path -> requested.getOrDefault(absolute(path), path);
    }

    private static Path absolute(Path path) {
        return path.toAbsolutePath().normalize();
    }

    private List<Step> plan(AnalysisType type) {
        return engines.stream()
                .map(engine ->
                        new Step(
                                engine,
                                engine.checks().stream()
                                        .filter(check -> config.isEnabled(check.id()))
                                        .filter(check ->
                                                type != AnalysisType.PRE_COMMIT
                                                        || check.priority()
                                                                <= PRE_COMMIT_MAX_PRIORITY)
                                        .sorted(Comparator.comparingInt(CheckInfo::priority))
                                        .toList()))
                .filter(step -> !step.selected().isEmpty())
                .sorted(Comparator.comparingInt(step -> step.selected().get(0).priority()))
                .toList();
    }

    private static Duration elapsedSince(long start) {
        return Duration.ofNanos(System.nanoTime() - start);
    }

    private record Step(CheckEngine engine, List<CheckInfo> selected) {

        List<String> checks() {
            return selected.stream().map(CheckInfo::id).toList();
        }
    }
}
