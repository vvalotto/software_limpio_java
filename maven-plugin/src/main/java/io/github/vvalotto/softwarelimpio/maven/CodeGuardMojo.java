package io.github.vvalotto.softwarelimpio.maven;

import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardCommand;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import picocli.CommandLine;

import java.util.List;

/** Revisa el código de todo el proyecto. Solo avisa: los hallazgos no hacen fallar a Maven. */
@Mojo(name = "codeguard", aggregator = true, threadSafe = true)
public final class CodeGuardMojo extends AgentMojo {

    /** Guarda los hallazgos actuales como línea de base en lugar de informarlos. */
    @Parameter(property = "softwarelimpio.updateBaseline", defaultValue = "false")
    private boolean updateBaseline;

    @Override
    CommandLine command() {
        return CodeGuardCommand.commandLine();
    }

    @Override
    List<String> arguments() {
        return updateBaseline
                ? List.of("--analysis-type=full", "--update-baseline")
                : List.of("--analysis-type=full");
    }

    @Override
    void fail(int exitCode) throws MojoExecutionException {
        throw new MojoExecutionException("CodeGuard no pudo ejecutarse (código " + exitCode + ")");
    }
}
