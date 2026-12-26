package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Baseline;
import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.ConfigFile;
import io.github.vvalotto.softwarelimpio.core.JsonReport;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.Callable;

/** Comando {@code codeguard}. */
@Command(
        name = "codeguard",
        mixinStandardHelpOptions = true,
        version = "CodeGuard para Java 0.1.0",
        description = "Revisa código Java y advierte sobre problemas de calidad. Nunca bloquea.",
        exitCodeListHeading = "%nCódigos de salida:%n",
        exitCodeList = {
            "0:El análisis se ejecutó, haya o no hallazgos.",
            "2:Los argumentos o la configuración no son válidos."
        })
public final class CodeGuardCommand implements Callable<Integer> {

    enum Format {
        text,
        json
    }

    private static final String BASELINE_NAME = "codeguard-baseline.json";

    @Spec private CommandSpec spec;

    @Parameters(
            paramLabel = "RUTA",
            defaultValue = ".",
            description = "Archivos o carpetas. Por defecto, la carpeta actual.")
    private List<Path> targets;

    @Option(
            names = {"-c", "--config"},
            paramLabel = "ARCHIVO",
            description =
                    "Configuración. Por defecto se busca softwarelimpio.toml desde la primera ruta"
                            + " hacia arriba.")
    private Path configFile;

    @Option(
            names = {"-f", "--format"},
            paramLabel = "FORMATO",
            defaultValue = "text",
            description = "Formato de salida: ${COMPLETION-CANDIDATES}.")
    private Format format;

    @Option(
            names = {"-a", "--analysis-type"},
            paramLabel = "TIPO",
            defaultValue = "pre-commit",
            description = "Tipo de análisis: pre-commit, pr-review o full.")
    private AnalysisType analysisType;

    @Option(
            names = {"-t", "--time-budget"},
            paramLabel = "SEGUNDOS",
            description = "Límite de tiempo de toda la corrida. En pre-commit, 5 por defecto.")
    private Double timeBudget;

    @Option(
            names = {"-b", "--baseline"},
            paramLabel = "ARCHIVO",
            description =
                    "Línea de base: hallazgos conocidos que no se informan. Por defecto se busca "
                            + BASELINE_NAME
                            + " desde la primera ruta hacia arriba.")
    private Path baselineFile;

    @Option(
            names = "--update-baseline",
            description =
                    "Guarda los hallazgos actuales como línea de base. Conviene darle la raíz del"
                            + " proyecto, porque reemplaza la anterior.")
    private boolean updateBaseline;

    @Option(
            names = "--install-hook",
            description =
                    "Instala el hook de pre-commit en el repositorio de la primera ruta y termina.")
    private boolean installHook;

    /** Punto de entrada. */
    public static void main(String[] args) {
        System.exit(
                commandLine()
                        .setOut(new PrintWriter(System.out, true, StandardCharsets.UTF_8))
                        .setErr(new PrintWriter(System.err, true, StandardCharsets.UTF_8))
                        .execute(args));
    }

    static CommandLine commandLine() {
        return new CommandLine(new CodeGuardCommand())
                .registerConverter(AnalysisType.class, CodeGuardCommand::parseAnalysisType);
    }

    @Override
    public Integer call() throws IOException {
        validateArguments();
        if (installHook) {
            return installHook();
        }
        Optional<Path> knownFile = findBaseline();
        CodeGuardConfig config = loadConfig();
        CodeGuard codeGuard = new CodeGuard(config);
        warnAboutUnknownKeys(config, codeGuard);

        List<Path> files = SourceFiles.collect(targets, config.excludePatterns());
        Optional<Duration> budget =
                Optional.ofNullable(timeBudget)
                        .map(seconds -> Duration.ofMillis(Math.round(seconds * 1000)));
        if (updateBaseline) {
            return saveBaseline(
                    codeGuard.run(files, AnalysisType.FULL, Optional.empty()), knownFile);
        }
        AnalysisReport report = codeGuard.run(files, analysisType, budget);
        if (knownFile.isPresent()) {
            report = report.withoutKnown(loadBaseline(knownFile.get()));
        }

        print(report);
        return CommandLine.ExitCode.OK;
    }

    private void validateArguments() {
        for (Path target : targets) {
            if (!Files.exists(target)) {
                throw invalid("No existe " + target);
            }
        }
        if (timeBudget != null && !(timeBudget > 0 && timeBudget <= Integer.MAX_VALUE)) {
            throw invalid("El límite de tiempo debe ser mayor que cero");
        }
    }

    private void print(AnalysisReport report) {
        PrintWriter out = out();
        if (format == Format.json) {
            out.println(JsonReport.render(report, LocalDateTime.now()));
        } else {
            out.print(TextReport.render(report));
        }
        out.flush();
    }

    private int installHook() throws IOException {
        try {
            out().println("Hook instalado en " + PreCommitHook.install(targets.get(0)));
            return CommandLine.ExitCode.OK;
        } catch (IllegalStateException e) {
            throw invalid(e.getMessage(), e);
        }
    }

    private Optional<Path> findBaseline() {
        if (baselineFile != null && !updateBaseline && !Files.isRegularFile(baselineFile)) {
            throw invalid("No existe la línea de base " + baselineFile);
        }
        return Optional.ofNullable(baselineFile)
                .or(() -> ConfigFile.findFrom(targets.get(0), BASELINE_NAME));
    }

    private Baseline loadBaseline(Path file) throws IOException {
        try {
            return Baseline.load(file);
        } catch (ConfigException e) {
            throw invalid(e.getMessage(), e);
        }
    }

    private int saveBaseline(AnalysisReport report, Optional<Path> existing) throws IOException {
        if (!report.isComplete()) {
            throw invalid(
                    "La línea de base no se guardó porque el análisis quedó incompleto: "
                            + report.failures());
        }
        Path file = existing.orElseGet(this::defaultBaseline);
        Baseline.of(report.findings(), file).save();
        out().printf("%d hallazgos guardados en %s%n", report.findings().size(), file);
        return CommandLine.ExitCode.OK;
    }

    /** Junto a la configuración o, si no hay, en la carpeta de la primera ruta. */
    private Path defaultBaseline() {
        return Optional.ofNullable(configFile)
                .or(() -> ConfigFile.findFrom(targets.get(0)))
                .map(config -> config.toAbsolutePath().resolveSibling(BASELINE_NAME))
                .orElseGet(this::baselineInFirstTarget);
    }

    private Path baselineInFirstTarget() {
        Path target = targets.get(0).toAbsolutePath().normalize();
        return Files.isDirectory(target)
                ? target.resolve(BASELINE_NAME)
                : target.resolveSibling(BASELINE_NAME);
    }

    private PrintWriter out() {
        return spec.commandLine().getOut();
    }

    private CodeGuardConfig loadConfig() throws IOException {
        if (configFile != null && !Files.isRegularFile(configFile)) {
            throw invalid("No existe el archivo de configuración " + configFile);
        }
        Optional<Path> file =
                Optional.ofNullable(configFile).or(() -> ConfigFile.findFrom(targets.get(0)));
        try {
            return file.isPresent() ? CodeGuardConfig.load(file.get()) : CodeGuardConfig.defaults();
        } catch (ConfigException e) {
            throw invalid(e.getMessage(), e);
        }
    }

    private void warnAboutUnknownKeys(CodeGuardConfig config, CodeGuard codeGuard) {
        TreeSet<String> unknown = new TreeSet<>(config.unknownKeys());
        config.checks().keySet().stream()
                .filter(check -> !codeGuard.availableChecks().contains(check))
                .forEach(check -> unknown.add("checks." + check));
        PrintWriter err = spec.commandLine().getErr();
        unknown.forEach(key ->
                err.println("Aviso: [codeguard] no reconoce la clave '" + key + "' y la ignora"));
        err.flush();
    }

    private CommandLine.ParameterException invalid(String message) {
        return invalid(message, null);
    }

    private CommandLine.ParameterException invalid(String message, Throwable cause) {
        return new CommandLine.ParameterException(spec.commandLine(), message, cause);
    }

    private static AnalysisType parseAnalysisType(String text) {
        return switch (text) {
            case "pre-commit" -> AnalysisType.PRE_COMMIT;
            case "pr-review" -> AnalysisType.PR_REVIEW;
            case "full" -> AnalysisType.FULL;
            default ->
                    throw new CommandLine.TypeConversionException(
                            "'" + text + "' no es pre-commit, pr-review ni full");
        };
    }
}
