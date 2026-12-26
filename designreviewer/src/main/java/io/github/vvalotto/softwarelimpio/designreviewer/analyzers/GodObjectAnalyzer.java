package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.SolidPrinciple;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Clases que se ocupan de todo: demasiados métodos públicos o demasiadas líneas.
 *
 * <p>Entre los métodos no cuentan los getters y setters ni {@code equals}, {@code hashCode} y
 * {@code toString}. Las interfaces se miden solo en líneas: de sus métodos se ocupa {@code
 * fat_interface}.
 */
public final class GodObjectAnalyzer implements DesignAnalyzer {

    private static final double BASE_EFFORT = 3;
    private static final int LINES_PER_BLOCK = 50;

    @Override
    public String id() {
        return "god_object";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        return project.types().stream().flatMap(type -> review(type, config).stream()).toList();
    }

    private Optional<Finding> review(TypeModel type, DesignReviewerConfig config) {
        int maxMethods = config.limit(Limit.MAX_GOD_OBJECT_METHODS);
        int maxLines = config.limit(Limit.MAX_GOD_OBJECT_LINES);
        int methods = publicMethods(type);
        List<String> excesses = new ArrayList<>();
        if (methods > maxMethods) {
            excesses.add("%d métodos públicos (máximo %d)".formatted(methods, maxMethods));
        }
        if (type.lines() > maxLines) {
            excesses.add("%d líneas (máximo %d)".formatted(type.lines(), maxLines));
        }
        if (excesses.isEmpty()) {
            return Optional.empty();
        }
        boolean byMethods = methods > maxMethods;
        int excess =
                Math.max(0, methods - maxMethods)
                        + Math.max(0, type.lines() - maxLines) / LINES_PER_BLOCK;
        return Optional.of(
                DesignFinding.of(id(), type)
                        .criticalIf(true)
                        .measured(
                                byMethods ? methods : type.lines(),
                                byMethods ? maxMethods : maxLines)
                        .breaks(SolidPrinciple.S, "GodObject")
                        .suggest(
                                "Conviene separar cada responsabilidad en su propia clase.",
                                BASE_EFFORT + excess * 0.5)
                        .say(
                                "'%s' se ocupa de demasiadas cosas: tiene %s."
                                        .formatted(
                                                type.simpleName(), String.join(" y ", excesses))));
    }

    private static int publicMethods(TypeModel type) {
        if (type.kind() == TypeKind.INTERFACE) {
            return 0;
        }
        return (int)
                type.methods().stream()
                        .filter(method -> method.isPublic())
                        .filter(method -> !method.isAccessor() && !method.isObjectMethod())
                        .count();
    }
}
