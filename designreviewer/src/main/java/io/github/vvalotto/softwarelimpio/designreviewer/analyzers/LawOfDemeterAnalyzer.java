package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignAnalyzer;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignFinding;
import io.github.vvalotto.softwarelimpio.designreviewer.DesignReviewerConfig;
import io.github.vvalotto.softwarelimpio.designreviewer.Limit;
import io.github.vvalotto.softwarelimpio.designreviewer.model.AccessChain;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Métodos que recorren la estructura interna de otros objetos (Ley de Demeter).
 *
 * <p>Sigue cada cadena por los tipos del proyecto. Por eso no cuentan los streams, los textos ni
 * nada de la biblioteca estándar, y tampoco los builders.
 */
public final class LawOfDemeterAnalyzer implements DesignAnalyzer {

    private static final double EFFORT_HOURS = 0.5;

    @Override
    public String id() {
        return "law_of_demeter";
    }

    @Override
    public List<Finding> analyze(ProjectModel project, DesignReviewerConfig config) {
        int max = config.limit(Limit.MAX_DEMETER_DEPTH);
        List<Finding> findings = new ArrayList<>();
        for (TypeModel type : project.types()) {
            for (MethodModel method : type.executables()) {
                Set<String> reported = new HashSet<>();
                for (AccessChain chain : method.usage().chains()) {
                    int depth = depth(chain, type, project);
                    if (depth > max && reported.add(chain.text())) {
                        findings.add(finding(type, method, chain, depth, max));
                    }
                }
            }
        }
        return findings;
    }

    /** Accesos a objetos del proyecto antes de llegar a un tipo ajeno o a una operación. */
    private static int depth(AccessChain chain, TypeModel from, ProjectModel project) {
        Optional<TypeModel> receiver = project.find(chain.rootType(), from);
        int depth = 0;
        for (String step : chain.steps()) {
            if (receiver.isEmpty()) {
                return depth;
            }
            TypeModel current = receiver.get();
            Optional<Member> member = member(step, current, project);
            if (member.isEmpty()) {
                return depth;
            }
            receiver = project.find(member.get().type(), member.get().owner());
            if (receiver.filter(LawOfDemeterAnalyzer::isBuilder).isPresent()) {
                return depth;
            }
            depth++;
        }
        return depth;
    }

    /** Una clase con métodos que reciben algo y devuelven el mismo tipo, para encadenarlos. */
    private static boolean isBuilder(TypeModel type) {
        return type.kind() == TypeKind.CLASS
                && type.methods().stream()
                        .filter(method -> !method.isStatic() && !method.parameters().isEmpty())
                        .anyMatch(method -> method.returnType().equals(type.name()));
    }

    private static Optional<Member> member(String step, TypeModel type, ProjectModel project) {
        return Stream.concat(Stream.of(type), project.ancestors(type).stream())
                .flatMap(owner -> memberType(step, owner).map(found -> new Member(owner, found)))
                .findFirst();
    }

    private static Stream<String> memberType(String step, TypeModel type) {
        if (!step.contains("/")) {
            return Stream.ofNullable(type.attributes().get(step));
        }
        Stream<String> declared =
                type.methods().stream()
                        .filter(method -> method.callName().equals(step))
                        .map(MethodModel::returnType);
        boolean isComponent = type.kind() == TypeKind.RECORD && step.endsWith("/0");
        String component = step.substring(0, step.indexOf('/'));
        return Stream.concat(
                declared,
                isComponent ? Stream.ofNullable(type.attributes().get(component)) : Stream.empty());
    }

    private Finding finding(
            TypeModel type, MethodModel method, AccessChain chain, int depth, int max) {
        return DesignFinding.of(id(), type)
                .at(chain.line())
                .measured(depth, max)
                .smell("LawOfDemeter")
                .suggest(
                        "Conviene pedirle el dato al primer objeto y que él lo resuelva.",
                        EFFORT_HOURS)
                .say(
                        "'%s' recorre la estructura interna de otros objetos: %s."
                                .formatted(Names.of(type, method), chain.text()));
    }

    private record Member(TypeModel owner, String type) {}
}
