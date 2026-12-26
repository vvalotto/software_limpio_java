package io.github.vvalotto.softwarelimpio.designreviewer.source;

import io.github.vvalotto.softwarelimpio.designreviewer.model.Body;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ParameterModel;

import net.sourceforge.pmd.lang.java.ast.ASTAssignmentExpression;
import net.sourceforge.pmd.lang.java.ast.ASTBlock;
import net.sourceforge.pmd.lang.java.ast.ASTClassType;
import net.sourceforge.pmd.lang.java.ast.ASTConstructorCall;
import net.sourceforge.pmd.lang.java.ast.ASTExecutableDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTExpression;
import net.sourceforge.pmd.lang.java.ast.ASTExpressionStatement;
import net.sourceforge.pmd.lang.java.ast.ASTFormalParameter;
import net.sourceforge.pmd.lang.java.ast.ASTMethodDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTReturnStatement;
import net.sourceforge.pmd.lang.java.ast.ASTStatement;
import net.sourceforge.pmd.lang.java.ast.ASTThrowStatement;
import net.sourceforge.pmd.lang.java.ast.ASTType;
import net.sourceforge.pmd.lang.java.ast.ModifierOwner.Visibility;
import net.sourceforge.pmd.lang.java.ast.QualifiableExpression;
import net.sourceforge.pmd.lang.java.metrics.JavaMetrics;
import net.sourceforge.pmd.lang.metrics.MetricsUtil;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Lee un método o un constructor. */
final class MethodReader {

    private static final Set<String> REFUSALS =
            Set.of(
                    "UnsupportedOperationException",
                    "NotImplementedException",
                    "NotImplementedError");

    private final ASTExecutableDeclaration method;
    private final Predicate<ASTExpression> isOwnField;

    MethodReader(ASTExecutableDeclaration method, Predicate<ASTExpression> isOwnField) {
        this.method = method;
        this.isOwnField = isOwnField;
    }

    MethodModel read() {
        return new MethodModel(
                method.getName(),
                method.getFormalParameters()
                        .children(ASTFormalParameter.class)
                        .toList(MethodReader::parameter),
                returnType(),
                method.getReportLocation().getStartLine(),
                method.isStatic(),
                method.getVisibility() == Visibility.V_PUBLIC,
                isOverride(),
                isAccessor(),
                body(),
                Lines.of(method),
                method.getBody() == null ? 0 : MetricsUtil.computeMetric(JavaMetrics.CYCLO, method),
                new UsageReader(method, isOwnField).read());
    }

    private static ParameterModel parameter(ASTFormalParameter parameter) {
        ASTType type = parameter.getTypeNode();
        return new ParameterModel(
                parameter.getVarId().getName(),
                simpleName(type),
                TypeNames.ofOrText(type),
                TypeNames.text(type),
                parameter.isVarargs(),
                (int)
                        parameter.getVarId().getLocalUsages().stream()
                                .filter(use ->
                                        use.getParent() instanceof QualifiableExpression access
                                                && access.getQualifier() == use)
                                .count());
    }

    private static String simpleName(ASTType type) {
        return type instanceof ASTClassType classType
                ? classType.getSimpleName()
                : TypeNames.text(type);
    }

    private String returnType() {
        return method instanceof ASTMethodDeclaration declaration
                ? TypeNames.ofOrText(declaration.getResultTypeNode())
                : method.getName();
    }

    private boolean isOverride() {
        return method instanceof ASTMethodDeclaration declaration && (declaration.isOverride());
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
        return method instanceof ASTMethodDeclaration
                && statements.size() == 1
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
}
