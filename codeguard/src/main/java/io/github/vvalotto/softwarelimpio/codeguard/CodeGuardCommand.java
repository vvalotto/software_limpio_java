package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.JsonReport;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;
import io.github.vvalotto.softwarelimpio.core.TextReport;
import io.github.vvalotto.softwarelimpio.core.cli.BaselineOptions;
import io.github.vvalotto.softwarelimpio.core.cli.CommonOptions;
import io.github.vvalotto.softwarelimpio.core.cli.Version;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

/** Comando {@code codeguard}. */
@Command(
        name = "codeguard",
        mixinStandardHelpOptions = true,
        versionProvider = Version.class,
        description = "Revisa código Java y advierte sobre problemas de calidad. Nunca bloquea.",
        exitCodeListHeading = "%nCódigos de salida:%n",
        exitCodeList = {
            "0:El análisis se ejecutó, haya o no hallazgos.",
            "2:Los argumentos o la configuración no son válidos."
        })
public final class CodeGuardCommand implements Callable<Integer> {

    @Mixin private CommonOptions options;

    @Mixin private BaselineOptions baseline;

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
            names = "--install-hook",
            description =
                    "Instala el hook de pre-commit en el repositorio de la primera ruta y termina.")
    private boolean installHook;

    /** Punto de entrada. */
    public static void main(String[] args) {
        System.exit(CommonOptions.onTerminal(commandLine()).execute(args));
    }

    /** Comando listo para ejecutar, también desde el plugin de Maven. */
    public static CommandLine commandLine() {
        return new CommandLine(new CodeGuardCommand())
                .registerConverter(AnalysisType.class, CodeGuardCommand::parseAnalysisType);
    }

    @Override
    public Integer call() throws IOException {
        options.validate();
        baseline.validate(options);
        if (timeBudget != null && !(timeBudget > 0 && timeBudget <= Integer.MAX_VALUE)) {
            throw options.invalid("El límite de tiempo debe ser mayor que cero");
        }
        if (installHook) {
            installHook();
        } else {
            analyze();
        }
        return CommandLine.ExitCode.OK;
    }

    private void analyze() throws IOException {
        CodeGuardConfig config =
                options.loadConfig(CodeGuardConfig::load, CodeGuardConfig.defaults());
        CodeGuard codeGuard = new CodeGuard(config);
        options.warnAboutUnknownKeys(
                config.unknownKeys(), config.checks(), codeGuard.availableChecks());

        List<Path> files = SourceFiles.collect(options.targets(), config.excludePatterns());
        if (baseline.updatesBaseline()) {
            baseline.save(codeGuard.run(files, AnalysisType.FULL, Optional.empty()), options);
            return;
        }
        Optional<Duration> budget =
                Optional.ofNullable(timeBudget)
                        .map(seconds -> Duration.ofMillis(Math.round(seconds * 1000)));
        AnalysisReport report =
                baseline.withoutKnown(codeGuard.run(files, analysisType, budget), options);
        PrintWriter out = options.out();
        if (options.isJson()) {
            out.println(JsonReport.render(report, LocalDateTime.now()));
        } else {
            out.print(TextReport.render("CodeGuard", report));
        }
        out.flush();
    }

    private void installHook() throws IOException {
        try {
            options.out()
                    .println(
                            "Hook instalado en " + PreCommitHook.install(options.targets().get(0)));
        } catch (IllegalStateException e) {
            throw options.invalid(e.getMessage(), e);
        }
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
