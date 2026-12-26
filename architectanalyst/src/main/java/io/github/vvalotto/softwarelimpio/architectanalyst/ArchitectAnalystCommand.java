package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.architectanalyst.history.History;
import io.github.vvalotto.softwarelimpio.architectanalyst.history.Snapshot;
import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;
import io.github.vvalotto.softwarelimpio.core.cli.CommonOptions;
import io.github.vvalotto.softwarelimpio.core.cli.Version;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

/** Comando {@code architectanalyst}. */
@Command(
        name = "architectanalyst",
        mixinStandardHelpOptions = true,
        versionProvider = Version.class,
        description =
                "Mide la arquitectura de un proyecto Java compilado y la compara con la corrida"
                        + " anterior. Nunca bloquea.",
        exitCodeListHeading = "%nCódigos de salida:%n",
        exitCodeList = {
            "0:El análisis se completó, haya o no hallazgos.",
            "2:Los argumentos, la configuración o el historial no son válidos.",
            "3:El análisis quedó incompleto y no se guardó en el historial."
        })
public final class ArchitectAnalystCommand implements Callable<Integer> {

    /** Código de salida de un análisis que no pudo revisar todo. */
    public static final int INCOMPLETE = 3;

    @Mixin private CommonOptions options;

    @Option(
            names = {"-s", "--sprint-id"},
            paramLabel = "SPRINT",
            description =
                    "Identificador del sprint, por ejemplo sprint-12. La comparación se hace con"
                            + " la última corrida de otro sprint.")
    private String sprint;

    /** Punto de entrada. */
    public static void main(String[] args) {
        System.exit(CommonOptions.onTerminal(commandLine()).execute(args));
    }

    /** Comando listo para ejecutar, también desde el plugin de Maven. */
    public static CommandLine commandLine() {
        return new CommandLine(new ArchitectAnalystCommand())
                .setExecutionExceptionHandler((exception, command, parsed) -> {
                    command.getErr().println("El análisis falló: " + exception);
                    return INCOMPLETE;
                });
    }

    @Override
    public Integer call() throws IOException {
        options.validate();
        ArchitectAnalystConfig config =
                options.loadConfig(ArchitectAnalystConfig::load, ArchitectAnalystConfig.defaults());
        ArchitectAnalyst analyst = new ArchitectAnalyst(config);
        options.warnAboutUnknownKeys(
                config.unknownKeys(), config.checks(), analyst.availableChecks());

        List<Path> files = SourceFiles.collect(options.targets(), config.excludePatterns());
        ArchitectureReport report = analyst.run(files);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        History history = new History(config.history());
        List<String> targets = targetsFrom(config.history());
        report = previous(history, targets).map(report::comparedWith).orElse(report);
        options.out()
                .print(
                        options.isJson()
                                ? ArchitectureJson.render(report, sprint, now)
                                : ArchitectureText.render(report, sprint));
        options.out().flush();
        if (!report.isComplete()) {
            return INCOMPLETE;
        }
        if (!report.results().isEmpty()) {
            history.append(report.toSnapshot(sprint, targets, now));
        }
        return CommandLine.ExitCode.OK;
    }

    private Optional<Snapshot> previous(History history, List<String> targets) throws IOException {
        try {
            return history.previous(sprint, targets);
        } catch (ConfigException e) {
            throw options.invalid(e.getMessage(), e);
        }
    }

    /** Rutas relativas al historial, para que valgan en cualquier copia del proyecto. */
    private List<String> targetsFrom(Path history) {
        Path folder = history.toAbsolutePath().normalize().getParent();
        return options.targets().stream()
                .map(target -> folder.relativize(target.toAbsolutePath().normalize()))
                .map(target -> target.toString().replace('\\', '/'))
                .sorted()
                .toList();
    }
}
