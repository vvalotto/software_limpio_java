package io.github.vvalotto.softwarelimpio.codeguard;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Instala el hook de Git que ejecuta CodeGuard antes de cada commit. */
final class PreCommitHook {

    private static final String MARK = "# Instalado por CodeGuard";

    private static final String SCRIPT =
            """
            #!/bin/sh
            %s
            # Revisa los archivos Java del commit. Solo advierte: nunca lo impide.
            jar=%s
            if [ ! -f "$jar" ]; then
              echo "CodeGuard no se ejecutó: falta $jar" >&2
              exit 0
            fi
            git diff --cached --name-only --diff-filter=ACMR -z -- '*.java' |
              xargs -0 sh -c '[ $# -eq 0 ] || java -jar "$0" -- "$@"' "$jar"
            exit 0
            """;

    private PreCommitHook() {}

    /** Instala el hook con el JAR en ejecución y devuelve dónde quedó. */
    static Path install(Path target) throws IOException {
        return install(target, runningJar());
    }

    static Path install(Path target, Path jar) throws IOException {
        Path folder = Files.isDirectory(target) ? target : target.toAbsolutePath().getParent();
        Path root = Path.of(git(folder, "rev-parse", "--show-toplevel")).toRealPath();
        Path common = folder.resolve(git(folder, "rev-parse", "--git-common-dir")).toRealPath();
        Path hooks =
                folder.toRealPath()
                        .resolve(git(folder, "rev-parse", "--git-path", "hooks"))
                        .normalize();
        if (!hooks.startsWith(root) && !hooks.startsWith(common)) {
            throw new IllegalStateException(
                    "Git usa hooks compartidos por varios repositorios ("
                            + hooks
                            + "). No se instaló nada para no afectar a los demás.");
        }
        Path hook = hooks.resolve("pre-commit");
        if (Files.exists(hook) && !Files.readString(hook).contains(MARK)) {
            throw new IllegalStateException("Ya existe otro hook en " + hook + ". No se modificó.");
        }
        Files.createDirectories(hooks);
        Files.writeString(hook, SCRIPT.formatted(MARK, quoted(jar.toAbsolutePath())));
        if (!hook.toFile().setExecutable(true)) {
            throw new IOException("No se pudo dar permiso de ejecución a " + hook);
        }
        return hook;
    }

    private static String quoted(Path path) {
        return "'" + path.toString().replace("'", "'\\''") + "'";
    }

    private static Path runningJar() {
        try {
            Path location =
                    Path.of(
                            PreCommitHook.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI());
            if (!Files.isRegularFile(location)) {
                throw new IllegalStateException(
                        "El hook solo se puede instalar ejecutando codeguard.jar");
            }
            return location;
        } catch (URISyntaxException e) {
            throw new IllegalStateException("No se pudo ubicar codeguard.jar", e);
        }
    }

    private static String git(Path folder, String... arguments) throws IOException {
        List<String> command = new ArrayList<>(List.of("git", "-C", folder.toString()));
        command.addAll(List.of(arguments));
        Process process =
                new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (process.waitFor() != 0) {
                throw new IllegalStateException(folder + " no está en un repositorio Git");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la consulta a Git", e);
        }
        return output.strip();
    }
}
