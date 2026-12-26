package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Pares de clases que dependen una de la otra, aunque estén en el mismo paquete.
 *
 * <p>No cuenta que una interfaz ofrezca métodos para crear sus implementaciones, como {@code
 * List.of}. Se informa en las dos. Los ciclos más largos, entre paquetes, son tarea de
 * ArchitectAnalyst.
 */
public final class CircularDependencyAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_SIDE = 1;

    @Override
    public String id() {
        return "circular_dependencies";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            dependencies(type, project)
                    .filter(other -> dependencies(other, project).anyMatch(type::equals))
                    .filter(other ->
                            !implementsInterface(type, other, project)
                                    && !implementsInterface(other, type, project))
                    .map(other -> finding(type, other))
                    .forEach(findings::add);
        }
        return findings;
    }

    private static Stream<TypeModel> dependencies(TypeModel type, ProjectModel project) {
        return type.references().stream()
                .sorted()
                .flatMap(name -> project.find(name, type).stream());
    }

    private static boolean implementsInterface(
            TypeModel type, TypeModel other, ProjectModel project) {
        return type.interfaces().stream()
                .anyMatch(name -> project.find(name, type).filter(other::equals).isPresent());
    }

    private Finding finding(TypeModel type, TypeModel other) {
        return DesignFinding.of(id(), type)
                .criticalIf(true)
                .measured(1, 0)
                .suggest(
                        "Conviene dejar una sola dirección: extraer lo común o usar una interfaz.",
                        EFFORT_PER_SIDE)
                .say(
                        "'%s' y '%s' dependen una de la otra."
                                .formatted(type.simpleName(), other.simpleName()));
    }
}
