package io.github.vvalotto.softwarelimpio.designreviewer.source;

import io.github.vvalotto.softwarelimpio.designreviewer.model.Body;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;

import net.sourceforge.pmd.lang.java.ast.ASTAssignableExpr.ASTNamedReferenceExpr;
import net.sourceforge.pmd.lang.java.ast.ASTAssignmentExpression;
import net.sourceforge.pmd.lang.java.ast.ASTBlock;
import net.sourceforge.pmd.lang.java.ast.ASTClassType;
import net.sourceforge.pmd.lang.java.ast.ASTConstructorCall;
import net.sourceforge.pmd.lang.java.ast.ASTExpression;
import net.sourceforge.pmd.lang.java.ast.ASTExpressionStatement;
import net.sourceforge.pmd.lang.java.ast.ASTFormalParameter;
import net.sourceforge.pmd.lang.java.ast.ASTMethodCall;
import net.sourceforge.pmd.lang.java.ast.ASTMethodDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTReturnStatement;
import net.sourceforge.pmd.lang.java.ast.ASTStatement;
import net.sourceforge.pmd.lang.java.ast.ASTThisExpression;
import net.sourceforge.pmd.lang.java.ast.ASTThrowStatement;
import net.sourceforge.pmd.lang.java.ast.ASTType;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Lee un método. */
final class MethodReader {

    private static final Set<String> REFUSALS =
            Set.of(
                    "UnsupportedOperationException",
                    "NotImplementedException",
                    "NotImplementedError");

    private final ASTMethodDeclaration method;
    private final Predicate<ASTExpression> isOwnField;

    MethodReader(ASTMethodDeclaration method, Predicate<ASTExpression> isOwnField) {
        this.method = method;
        this.isOwnField = isOwnField;
    }

    MethodModel read() {
        return new MethodModel(
                method.getName(),
                method.getFormalParameters()
                        .children(ASTFormalParameter.class)
                        .toList(parameter -> simpleName(parameter.getTypeNode())),
                method.getReportLocation().getStartLine(),
                method.isStatic(),
                isAccessor(),
                body(),
                fields(),
                calls());
    }

    private static String simpleName(ASTType type) {
        return type instanceof ASTClassType classType
                ? classType.getSimpleName()
                : type.getText().toString();
    }

    private Body body() {
        ASTBlock block = method.getBody();
        if (block == null) {
            return Body.NONE;
        }
        List<ASTStatement> statements = block.toList();
        if (statements.isEmpty()) {
            return Body.EMPTY;
        }
        boolean refuses =
                statements.size() == 1
                        && statements.get(0) instanceof ASTThrowStatement thrown
                        && thrown.getExpr() instanceof ASTConstructorCall exception
                        && REFUSALS.contains(exception.getTypeNode().getSimpleName());
        return refuses ? Body.REFUSES : Body.REAL;
    }

    private boolean isAccessor() {
        List<ASTStatement> statements =
                method.getBody() == null ? List.of() : method.getBody().toList();
        return statements.size() == 1
                && (isGetter(statements.get(0)) || isSetter(statements.get(0)));
    }

    private boolean isGetter(ASTStatement statement) {
        return statement instanceof ASTReturnStatement returned
                && method.getArity() == 0
                && isOwnField.test(returned.getExpr());
    }

    private boolean isSetter(ASTStatement statement) {
        return statement instanceof ASTExpressionStatement expression
                && method.getArity() == 1
                && expression.getExpr() instanceof ASTAssignmentExpression assignment
                && !assignment.isCompound()
                && isOwnField.test(assignment.getLeftOperand());
    }

    private Set<String> fields() {
        return method.descendants(ASTNamedReferenceExpr.class)
                .crossFindBoundaries()
                .toStream()
                .filter(isOwnField)
                .map(ASTNamedReferenceExpr::getName)
                .collect(Collectors.toSet());
    }

    private Set<String> calls() {
        return method.descendants(ASTMethodCall.class)
                .crossFindBoundaries()
                .toStream()
                .filter(call ->
                        call.getQualifier() == null
                                || call.getQualifier() instanceof ASTThisExpression)
                .map(call -> call.getMethodName() + "/" + call.getArguments().size())
                .collect(Collectors.toSet());
    }
}
