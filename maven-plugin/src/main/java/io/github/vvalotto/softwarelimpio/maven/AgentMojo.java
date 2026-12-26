package io.github.vvalotto.softwarelimpio.maven;

import io.github.vvalotto.softwarelimpio.core.cli.CommonOptions;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;

import picocli.CommandLine;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Ejecuta un agente una sola vez sobre la carpeta donde se llamó a Maven y sus módulos. */
abstract class AgentMojo extends AbstractMojo {

    @Parameter(defaultValue = "${session}", readonly = true, required = true)
    private MavenSession session;

    @Parameter(defaultValue = "${mojoExecution}", readonly = true, required = true)
    private MojoExecution execution;

    /** No ejecuta el agente. */
    @Parameter(property = "softwarelimpio.skip", defaultValue = "false")
    private boolean skip;

    /** Comando del agente. */
    abstract CommandLine command();

    /** Argumentos propios del agente, sin la carpeta. */
    abstract List<String> arguments();

    /** Interpreta un código de salida distinto de 0. */
    abstract void fail(int exitCode) throws MojoExecutionException, MojoFailureException;

    @Override
    public final void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Se omite porque softwarelimpio.skip está activado");
            return;
        }
        rejectPrematureRun();
        List<String> arguments = new ArrayList<>(arguments());
        arguments.add(root().toString());
        int exitCode =
                CommonOptions.onTerminal(command()).execute(arguments.toArray(String[]::new));
        if (exitCode != CommandLine.ExitCode.OK) {
            fail(exitCode);
        }
    }

    /** Relativa si se puede, para que el reporte muestre rutas cortas. */
    private Path root() {
        Path root = Path.of(session.getExecutionRootDirectory());
        return root.equals(Path.of("").toAbsolutePath()) ? Path.of(".") : root;
    }

    /**
     * Atado a una fase, Maven lo ejecutaría en el primer módulo, antes de compilar los demás, y el
     * resultado sería falso.
     */
    private void rejectPrematureRun() throws MojoExecutionException {
        if (execution.getLifecyclePhase() != null && session.getProjects().size() > 1) {
            throw new MojoExecutionException(
                    "En un proyecto con varios módulos, "
                            + execution.getGoal()
                            + " no puede ir dentro de <executions>. Ejecutalo después de compilar:"
                            + " mvn verify softwarelimpio:"
                            + execution.getGoal());
        }
    }
}
