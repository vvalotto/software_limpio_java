package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.core.SourceFiles;
import io.github.vvalotto.softwarelimpio.core.TextReport;
import io.github.vvalotto.softwarelimpio.core.cli.BaselineOptions;
import io.github.vvalotto.softwarelimpio.core.cli.CommonOptions;
import io.github.vvalotto.softwarelimpio.core.cli.Version;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

/** Comando {@code designreviewer}. */
@Command(
        name = "designreviewer",
        mixinStandardHelpOptions = true,
        versionProvider = Version.class,
        description =
                "Revisa el diseño de código Java. Solo avisa, salvo que la configuración active el"
                        + " bloqueo con block = true.",
        exitCodeListHeading = "%nCódigos de salida:%n",
        exitCodeList = {
            "0:El análisis se completó y nada bloquea.",
            "1:Hay hallazgos críticos y el bloqueo está activado.",
            "2:Los argumentos o la configuración no son válidos.",
            "3:El análisis quedó incompleto: el resultado no alcanza para aprobar."
        })
public final class DesignReviewerCommand implements Callable<Integer> {

    /** Código de salida cuando hay críticos y el bloqueo está activado. */
    public static final int BLOCKED = 1;

    /** Código de salida de un análisis que no pudo revisar todo. */
    public static final int INCOMPLETE = 3;

    @Mixin private CommonOptions options;

    @Mixin private BaselineOptions baseline;

    /** Punto de entrada. */
    public static void main(String[] args) {
        System.exit(CommonOptions.onTerminal(commandLine()).execute(args));
    }

    /** Comando listo para ejecutar, también desde el plugin de Maven. */
    public static CommandLine commandLine() {
        return new CommandLine(new DesignReviewerCommand())
                .setExecutionExceptionHandler((exception, command, parsed) -> {
                    command.getErr().println("El análisis falló: " + exception);
                    return INCOMPLETE;
                });
    }

    @Override
    public Integer call() throws IOException {
        options.validate();
        baseline.validate(options);
        DesignReviewerConfig config =
                options.loadConfig(DesignReviewerConfig::load, DesignReviewerConfig.defaults());
        DesignReviewer reviewer = new DesignReviewer(config);
        options.warnAboutUnknownKeys(
                config.unknownKeys(), config.checks(), reviewer.availableChecks());

        List<Path> files = SourceFiles.collect(options.targets(), config.excludePatterns());
        AnalysisReport report = reviewer.run(files);
        if (baseline.updatesBaseline()) {
            baseline.save(report, options);
            return CommandLine.ExitCode.OK;
        }
        AnalysisReport news = baseline.withoutKnown(report, options);
        boolean hasCriticals = !news.withSeverity(Severity.CRITICAL).isEmpty();
        boolean blocked = config.blocks() && hasCriticals;
        print(news, blocked);
        if (!report.isComplete()) {
            return INCOMPLETE;
        }
        return blocked ? BLOCKED : CommandLine.ExitCode.OK;
    }

    private void print(AnalysisReport report, boolean blocked) {
        PrintWriter out = options.out();
        if (options.isJson()) {
            out.println(DesignJson.render(report, blocked, LocalDateTime.now()));
        } else {
            out.print(TextReport.render("DesignReviewer", report));
            out.print(DesignSummary.render(report));
            if (blocked) {
                out.println("BLOQUEADO: hay hallazgos críticos nuevos.");
            } else if (!report.withSeverity(Severity.CRITICAL).isEmpty()) {
                out.println("Modo aviso: los hallazgos críticos no bloquean.");
            }
        }
        out.flush();
    }
}
