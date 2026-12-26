package io.github.vvalotto.softwarelimpio.core.cli;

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
    }

    /** Comprueba que un archivo recibido exista, si se indicó alguno. */
    void requireFile(String what, Path file) {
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

    /** Error de uso, que termina con código 2. */
    public CommandLine.ParameterException invalid(String message) {
        return invalid(message, null);
    }

    /** Error de uso con su causa. */
    public CommandLine.ParameterException invalid(String message, Throwable cause) {
        return new CommandLine.ParameterException(spec.commandLine(), message, cause);
    }

    /** Archivo de configuración que se usa, si hay uno. */
    Optional<Path> configuration() {
        return Optional.ofNullable(configFile).or(() -> ConfigFile.findFrom(targets.get(0)));
    }
}
