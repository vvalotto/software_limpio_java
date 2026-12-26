package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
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
        for (Path target : targets) {
            if (!Files.exists(target)) {
                throw invalid("No existe " + target);
            }
        }
        if (timeBudget != null && !(timeBudget > 0 && timeBudget <= Integer.MAX_VALUE)) {
            throw invalid("El límite de tiempo debe ser mayor que cero");
        }
        CodeGuardConfig config = loadConfig();
        CodeGuard codeGuard = new CodeGuard(config);
        warnAboutUnknownKeys(config, codeGuard);

        List<Path> files = SourceFiles.collect(targets, config.excludePatterns());
        Optional<Duration> budget =
                Optional.ofNullable(timeBudget)
                        .map(seconds -> Duration.ofMillis(Math.round(seconds * 1000)));
        AnalysisReport report = codeGuard.run(files, analysisType, budget);

        PrintWriter out = spec.commandLine().getOut();
        if (format == Format.json) {
            out.println(JsonReport.render(report, LocalDateTime.now()));
        } else {
            out.print(TextReport.render(report));
        }
        out.flush();
        return CommandLine.ExitCode.OK;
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
            throw invalid(e.getMessage());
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
        return new CommandLine.ParameterException(spec.commandLine(), message);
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
