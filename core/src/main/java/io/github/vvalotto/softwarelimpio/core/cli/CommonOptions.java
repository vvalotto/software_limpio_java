package io.github.vvalotto.softwarelimpio.core.cli;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;
import io.github.vvalotto.softwarelimpio.core.Baseline;
import io.github.vvalotto.softwarelimpio.core.ConfigException;
import io.github.vvalotto.softwarelimpio.core.ConfigFile;

import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/** Argumentos que comparten los comandos de los agentes y lo que se hace con ellos. */
public final class CommonOptions {

    enum Format {
        text,
        json
    }

    /** Lectura de la configuración de un agente. */
    @FunctionalInterface
    public interface ConfigLoader<T> {

        /** Lee el archivo dado. */
        T load(Path file) throws IOException;
    }

    @Spec(Spec.Target.MIXEE)
    private CommandSpec spec;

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

    /** Prepara la salida de un comando que se ejecuta desde la terminal. */
    public static CommandLine onTerminal(CommandLine command) {
        return command.setOut(new PrintWriter(System.out, true, StandardCharsets.UTF_8))
                .setErr(new PrintWriter(System.err, true, StandardCharsets.UTF_8));
    }

    /** Rutas a analizar. */
    public List<Path> targets() {
        return targets;
    }

    /** Indica si se pidió JSON. */
    public boolean isJson() {
        return format == Format.json;
    }

    /** Indica si se pidió guardar la línea de base en lugar de informar. */
    public boolean updatesBaseline() {
        return updateBaseline;
    }

    /** Salida del comando. */
    public PrintWriter out() {
        return spec.commandLine().getOut();
    }

    /** Comprueba que existan las rutas y archivos recibidos. */
    public void validate() {
        for (Path target : targets) {
            if (!Files.exists(target)) {
                throw invalid("No existe " + target);
            }
        }
        requireFile("el archivo de configuración", configFile);
        if (!updateBaseline) {
            requireFile("la línea de base", baselineFile);
        }
    }

    private void requireFile(String what, Path file) {
        if (file != null && !Files.isRegularFile(file)) {
            throw invalid("No existe " + what + " " + file);
        }
    }

    /** Lee la configuración o, si no hay archivo, usa la de por defecto. */
    public <T> T loadConfig(ConfigLoader<T> loader, T defaults) throws IOException {
        Optional<Path> file = configuration();
        try {
            return file.isPresent() ? loader.load(file.get()) : defaults;
        } catch (ConfigException e) {
            throw invalid(e.getMessage(), e);
        }
    }

    /** Avisa de las claves que nadie reconoce. */
    public void warnAboutUnknownKeys(
            Collection<String> unknownKeys,
            Map<String, Boolean> checks,
            Collection<String> available) {
        TreeSet<String> unknown = new TreeSet<>(unknownKeys);
        checks.keySet().stream()
                .filter(check -> !available.contains(check))
                .forEach(check -> unknown.add("checks." + check));
        PrintWriter err = spec.commandLine().getErr();
        unknown.forEach(key ->
                err.println(
                        "Aviso: ["
                                + spec.name()
                                + "] no reconoce la clave '"
                                + key
                                + "' y la ignora"));
        err.flush();
    }

    /** Quita del reporte los hallazgos de la línea de base, si hay una. */
    public AnalysisReport withoutKnown(AnalysisReport report) throws IOException {
        Optional<Path> file = baseline();
        try {
            return file.isPresent() ? report.withoutKnown(Baseline.load(file.get())) : report;
        } catch (ConfigException e) {
            throw invalid(e.getMessage(), e);
        }
    }

    /** Guarda los hallazgos del reporte como línea de base. */
    public void saveBaseline(AnalysisReport report) throws IOException {
        if (!report.isComplete()) {
            throw invalid(
                    "La línea de base no se guardó porque el análisis quedó incompleto: "
                            + report.failures());
        }
        Path file = baseline().orElseGet(this::newBaseline);
        Baseline.of(report.findings(), file).save();
        out().printf("%d hallazgos guardados en %s%n", report.findings().size(), file);
    }

    /** Error de uso, que termina con código 2. */
    public CommandLine.ParameterException invalid(String message) {
        return invalid(message, null);
    }

    /** Error de uso con su causa. */
    public CommandLine.ParameterException invalid(String message, Throwable cause) {
        return new CommandLine.ParameterException(spec.commandLine(), message, cause);
    }

    private Optional<Path> configuration() {
        return Optional.ofNullable(configFile).or(() -> ConfigFile.findFrom(targets.get(0)));
    }

    private Optional<Path> baseline() {
        return Optional.ofNullable(baselineFile)
                .or(() -> ConfigFile.findFrom(targets.get(0), baselineName()));
    }

    /** Junto a la configuración o, si no hay, en la carpeta de la primera ruta. */
    private Path newBaseline() {
        return configuration()
                .map(config -> config.toAbsolutePath().resolveSibling(baselineName()))
                .orElseGet(this::baselineInFirstTarget);
    }

    private Path baselineInFirstTarget() {
        Path target = targets.get(0).toAbsolutePath().normalize();
        return Files.isDirectory(target)
                ? target.resolve(baselineName())
                : target.resolveSibling(baselineName());
    }

    private String baselineName() {
        return spec.name() + "-baseline.json";
    }
}
