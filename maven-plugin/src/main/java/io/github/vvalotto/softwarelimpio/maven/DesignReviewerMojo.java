package io.github.vvalotto.softwarelimpio.maven;

import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerCommand;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import picocli.CommandLine;

import java.util.List;

/**
 * Revisa el diseño del proyecto compilado. Maven falla si el análisis queda incompleto o si hay
 * críticos nuevos y la configuración activa el bloqueo.
 */
@Mojo(name = "designreviewer", aggregator = true, threadSafe = true)
public final class DesignReviewerMojo extends AgentMojo {

    /** Guarda los hallazgos actuales como línea de base en lugar de informarlos. */
    @Parameter(property = "softwarelimpio.updateBaseline", defaultValue = "false")
    private boolean updateBaseline;

    @Override
    CommandLine command() {
        return DesignReviewerCommand.commandLine();
    }

    @Override
    List<String> arguments() {
        return updateBaseline ? List.of("--update-baseline") : List.of();
    }

    @Override
    void fail(int exitCode) throws MojoExecutionException, MojoFailureException {
        switch (exitCode) {
            case DesignReviewerCommand.BLOCKED ->
                    throw new MojoFailureException("DesignReviewer encontró críticos nuevos");
            case DesignReviewerCommand.INCOMPLETE ->
                    throw new MojoFailureException(
                            "El análisis de DesignReviewer quedó incompleto");
            default ->
                    throw new MojoExecutionException(
                            "DesignReviewer no pudo ejecutarse (código " + exitCode + ")");
        }
    }
}
