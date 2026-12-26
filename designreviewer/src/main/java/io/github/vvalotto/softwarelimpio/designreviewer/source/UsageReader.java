package io.github.vvalotto.softwarelimpio.designreviewer.source;

import io.github.vvalotto.softwarelimpio.designreviewer.model.AccessChain;
import io.github.vvalotto.softwarelimpio.designreviewer.model.Usage;

import net.sourceforge.pmd.lang.java.ast.ASTAssignableExpr.ASTNamedReferenceExpr;
import net.sourceforge.pmd.lang.java.ast.ASTExecutableDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTExpression;
import net.sourceforge.pmd.lang.java.ast.ASTFieldAccess;
import net.sourceforge.pmd.lang.java.ast.ASTMethodCall;
import net.sourceforge.pmd.lang.java.ast.ASTThisExpression;
import net.sourceforge.pmd.lang.java.ast.QualifiableExpression;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Lee qué usa un método: lo propio y lo de otros objetos. */
final class UsageReader {

    private final ASTExecutableDeclaration method;
    private final Predicate<ASTExpression> isOwnField;

    UsageReader(ASTExecutableDeclaration method, Predicate<ASTExpression> isOwnField) {
        this.method = method;
        this.isOwnField = isOwnField;
    }

    Usage read() {
        List<String> fields =
                method.descendants(ASTNamedReferenceExpr.class)
                        .crossFindBoundaries()
                        .toStream()
                        .filter(isOwnField)
                        .map(ASTNamedReferenceExpr::getName)
                        .toList();
        List<String> calls =
                method.descendants(ASTMethodCall.class)
                        .crossFindBoundaries()
                        .toStream()
                        .filter(call ->
                                call.getQualifier() == null
                                        || call.getQualifier() instanceof ASTThisExpression)
                        .map(UsageReader::step)
                        .toList();
        return new Usage(
                new HashSet<>(fields),
                new HashSet<>(calls),
                fields.size() + calls.size(),
                chains());
    }

    private List<AccessChain> chains() {
        return method.descendants(QualifiableExpression.class)
                .crossFindBoundaries()
                .toStream()
                .filter(expression -> !isInnerLink(expression))
                .flatMap(expression -> chain(expression).stream())
                .filter(chain -> chain.steps().size() > 1)
                .toList();
    }

    private static boolean isInnerLink(ASTExpression expression) {
        return expression.getParent() instanceof QualifiableExpression parent
                && parent.getQualifier() == expression;
    }

    private static Optional<AccessChain> chain(QualifiableExpression expression) {
        LinkedList<String> steps = new LinkedList<>();
        ASTExpression link = expression;
        while (isLink(link)) {
            steps.addFirst(step(link));
            link = ((QualifiableExpression) link).getQualifier();
        }
        if (!(link instanceof ASTNamedReferenceExpr root)) {
            return Optional.empty();
        }
        String text = root.getName() + "." + String.join(".", steps).replaceAll("/\\d+", "()");
        return TypeNames.of(root.getTypeMirror())
                .map(type ->
                        new AccessChain(
                                type, steps, text, expression.getReportLocation().getStartLine()));
    }

    /** {@code this.a} no es un eslabón: es el atributo {@code a}. */
    private static boolean isLink(ASTExpression expression) {
        return expression instanceof ASTMethodCall call && call.getQualifier() != null
                || expression instanceof ASTFieldAccess access
                        && !(access.getQualifier() instanceof ASTThisExpression);
    }

    private static String step(ASTExpression link) {
        return link instanceof ASTMethodCall call
                ? call.getMethodName() + "/" + call.getArguments().size()
                : ((ASTFieldAccess) link).getName();
    }
}
