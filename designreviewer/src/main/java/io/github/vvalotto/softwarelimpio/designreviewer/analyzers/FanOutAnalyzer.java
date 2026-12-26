package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Archivos que importan de demasiados paquetes. */
public final class FanOutAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_PER_PACKAGE = 0.25;

    @Override
    public String id() {
        return "fan_out";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_FAN_OUT);
        return firstTypeOfEachFile(project).stream()
                .filter(type -> type.importedPackages().size() > max)
                .map(type -> finding(type, max))
                .toList();
    }

    private static Collection<TypeModel> firstTypeOfEachFile(ProjectModel project) {
        return project.types().stream()
                .collect(
                        Collectors.toMap(
                                TypeModel::file,
                                type -> type,
                                (a, b) -> a.line() <= b.line() ? a : b,
                                () -> new TreeMap<>(Comparator.comparing(Path::toString))))
                .values();
    }

    private Finding finding(TypeModel type, int max) {
        int count = type.importedPackages().size();
        return DesignFinding.of(id(), type)
                .measured(count, max)
                .suggest(
                        "Conviene repartir el trabajo entre clases más enfocadas.",
                        (count - max) * EFFORT_PER_PACKAGE)
                .say(
                        "'%s' importa de %d paquetes, con un máximo de %d: %s."
                                .formatted(
                                        type.simpleName(),
                                        count,
                                        max,
                                        type.importedPackages().stream()
                                                .sorted()
                                                .collect(Collectors.joining(", "))));
    }
}
