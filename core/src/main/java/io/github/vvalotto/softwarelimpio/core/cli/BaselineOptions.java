package io.github.vvalotto.softwarelimpio.core.cli;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Baseline;
import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.ConfigFile;

import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Argumentos de los agentes que pueden omitir los hallazgos ya conocidos. */
public final class BaselineOptions {

    @Spec(Spec.Target.MIXEE)
    private CommandSpec spec;

    @Option(
            names = {"-b", "--baseline"},
            paramLabel = "ARCHIVO",
            description =
                    "Línea de base: hallazgos conocidos que no se informan. Por defecto se busca"
                            + " ${COMMAND-NAME}-baseline.json desde la primera ruta hacia arriba.")
    private Path baselineFile;

    @Option(
            names = "--update-baseline",
            description =
                    "Guarda los hallazgos actuales como línea de base. Conviene darle la raíz del"
                            + " proyecto, porque reemplaza la anterior.")
    private boolean updateBaseline;

    /** Indica si se pidió guardar la línea de base en lugar de informar. */
    public boolean updatesBaseline() {
        return updateBaseline;
    }

    /** Comprueba que exista la línea de base recibida. */
    public void validate(CommonOptions options) {
        if (!updateBaseline) {
            options.requireFile("la línea de base", baselineFile);
        }
    }

    /** Quita del reporte los hallazgos de la línea de base, si hay una. */
    public AnalysisReport withoutKnown(AnalysisReport report, CommonOptions options)
            throws IOException {
        Optional<Path> file = baseline(options);
        try {
            return file.isPresent() ? report.withoutKnown(Baseline.load(file.get())) : report;
        } catch (ConfigException e) {
            throw options.invalid(e.getMessage(), e);
        }
    }

    /** Guarda los hallazgos del reporte como línea de base. */
    public void save(AnalysisReport report, CommonOptions options) throws IOException {
        if (!report.isComplete()) {
            throw options.invalid(
                    "La línea de base no se guardó porque el análisis quedó incompleto: "
                            + report.failures());
        }
        Path file = baseline(options).orElseGet(() -> newBaseline(options));
        Baseline.of(report.findings(), file).save();
        options.out().printf("%d hallazgos guardados en %s%n", report.findings().size(), file);
    }

    private Optional<Path> baseline(CommonOptions options) {
        return Optional.ofNullable(baselineFile)
                .or(() -> ConfigFile.findFrom(options.targets().get(0), baselineName()));
    }

    /** Junto a la configuración o, si no hay, en la carpeta de la primera ruta. */
    private Path newBaseline(CommonOptions options) {
        return options.configuration()
                .map(config -> config.toAbsolutePath().resolveSibling(baselineName()))
                .orElseGet(() -> baselineInFirstTarget(options));
    }

    private Path baselineInFirstTarget(CommonOptions options) {
        Path target = options.targets().get(0).toAbsolutePath().normalize();
        return Files.isDirectory(target)
                ? target.resolve(baselineName())
                : target.resolveSibling(baselineName());
    }

    private String baselineName() {
        return spec.name() + "-baseline.json";
    }
}
