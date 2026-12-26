package io.github.vvalotto.softwarelimpio.maven;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystCommand;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import picocli.CommandLine;

import java.util.List;

/**
 * Mide la arquitectura del proyecto compilado y guarda el resultado en el historial. Los hallazgos
 * no hacen fallar a Maven; un análisis incompleto, sí.
 */
@Mojo(name = "architectanalyst", aggregator = true, threadSafe = true)
public final class ArchitectAnalystMojo extends AgentMojo {

    /** Identificador del sprint, por ejemplo sprint-12. */
    @Parameter(property = "softwarelimpio.sprintId")
    private String sprintId;

    @Override
    CommandLine command() {
        return ArchitectAnalystCommand.commandLine();
    }

    @Override
    List<String> arguments() {
        return sprintId == null ? List.of() : List.of("--sprint-id=" + sprintId);
    }

    @Override
    void fail(int exitCode) throws MojoExecutionException, MojoFailureException {
        if (exitCode == ArchitectAnalystCommand.INCOMPLETE) {
            throw new MojoFailureException("El análisis de ArchitectAnalyst quedó incompleto");
        }
        throw new MojoExecutionException(
                "ArchitectAnalyst no pudo ejecutarse (código " + exitCode + ")");
    }
}
