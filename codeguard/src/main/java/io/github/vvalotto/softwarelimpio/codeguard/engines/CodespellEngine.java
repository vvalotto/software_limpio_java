package io.github.vvalotto.softwarelimpio.codeguard.engines;

import io.github.vvalotto.softwarelimpio.codeguard.CheckEngine;
import io.github.vvalotto.softwarelimpio.codeguard.CheckInfo;
import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.codeguard.EngineResult;
import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Revisión ortográfica con codespell, un programa externo.
 *
 * <p>Está desactivada por defecto porque codespell solo conoce el inglés: en código con comentarios
 * en español casi todo lo que marca es correcto.
 */
public final class CodespellEngine implements CheckEngine {

    private static final String SPELLING = "spelling";
    private static final int TYPOS_FOUND = 65;
    private static final int FILES_PER_CALL = 200;
    private static final Pattern TYPO = Pattern.compile("(.+):(\\d+): (.+) ==> (.+)");

    private final String command;

    /** Usa el codespell instalado en el sistema. */
    public CodespellEngine() {
        this("codespell");
    }

    CodespellEngine(String command) {
        this.command = command;
    }

    @Override
    public String name() {
        return "codespell";
    }

    @Override
    public List<CheckInfo> checks() {
        return List.of(new CheckInfo(SPELLING, 5, false));
    }

    @Override
    public EngineResult analyze(List<Path> files, Set<String> checks, CodeGuardConfig config) {
        List<Finding> findings = new ArrayList<>();
        for (int from = 0; from < files.size(); from += FILES_PER_CALL) {
            List<Path> batch = files.subList(from, Math.min(from + FILES_PER_CALL, files.size()));
            findings.addAll(parse(execute(batch, config.spellingIgnoreWords())));
        }
        return new EngineResult(findings, List.of());
    }

    static List<Finding> parse(String output) {
        return output.lines()
                .map(TYPO::matcher)
                .filter(Matcher::matches)
                .map(typo ->
                        new Finding(
                                SPELLING,
                                Severity.WARNING,
                                "'%s' parece un error de ortografía. Sugerencia: %s."
                                        .formatted(typo.group(3), typo.group(4)),
                                Path.of(typo.group(1)),
                                Integer.parseInt(typo.group(2))))
                .toList();
    }

    private String execute(List<Path> files, List<String> ignoreWords) {
        List<String> arguments = new ArrayList<>(List.of(command));
        if (!ignoreWords.isEmpty()) {
            arguments.add("--ignore-words-list=" + String.join(",", ignoreWords));
        }
        arguments.add("--");
        files.forEach(file -> arguments.add(file.toString()));
        try {
            Process process = new ProcessBuilder(arguments).redirectErrorStream(true).start();
            process.getOutputStream().close();
            String output =
                    new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int code = process.waitFor();
            if (code != 0 && code != TYPOS_FOUND) {
                throw new IllegalStateException("codespell terminó con código " + code);
            }
            return output;
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se pudo ejecutar codespell. Se instala con 'pipx install codespell'", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la revisión ortográfica", e);
        }
    }
}
