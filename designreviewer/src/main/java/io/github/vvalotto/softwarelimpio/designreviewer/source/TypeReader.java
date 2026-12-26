package io.github.vvalotto.softwarelimpio.designreviewer.source;

import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeKind;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import net.sourceforge.pmd.lang.java.ast.ASTAnnotation;
import net.sourceforge.pmd.lang.java.ast.ASTAssignableExpr.ASTNamedReferenceExpr;
import net.sourceforge.pmd.lang.java.ast.ASTAssignmentExpression;
import net.sourceforge.pmd.lang.java.ast.ASTClassType;
import net.sourceforge.pmd.lang.java.ast.ASTCompilationUnit;
import net.sourceforge.pmd.lang.java.ast.ASTConstructorCall;
import net.sourceforge.pmd.lang.java.ast.ASTConstructorDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTExpression;
import net.sourceforge.pmd.lang.java.ast.ASTFieldDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTMethodDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTTypeDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTVariableDeclarator;
import net.sourceforge.pmd.lang.java.symbols.JClassSymbol;
import net.sourceforge.pmd.lang.java.symbols.JFieldSymbol;
import net.sourceforge.pmd.lang.java.symbols.JTypeDeclSymbol;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Lee los tipos de un archivo. */
final class TypeReader {

    private static final List<String> STANDARD_LIBRARY = List.of("java.", "javax.");

    private final ASTTypeDeclaration type;
    private final Path file;

    private TypeReader(ASTTypeDeclaration type, Path file) {
        this.type = type;
        this.file = file;
    }

    static List<TypeModel> read(ASTCompilationUnit unit, Path file) {
        return unit.descendants(ASTTypeDeclaration.class)
                .crossFindBoundaries()
                .filter(type -> !type.isAnonymous())
                .toList(type -> new TypeReader(type, file).read());
    }

    private TypeModel read() {
        return new TypeModel(
                type.getBinaryName(),
                type.getSimpleName(),
                kind(),
                type.isAbstract(),
                file,
                type.getReportLocation().getStartLine(),
                Optional.ofNullable(type.getSuperClassTypeNode()).flatMap(TypeReader::nameOf),
                references(),
                createdCollaborators(),
                methods());
    }

    private TypeKind kind() {
        if (type.isAnnotation()) {
            return TypeKind.ANNOTATION;
        }
        if (type.isInterface()) {
            return TypeKind.INTERFACE;
        }
        if (type.isRecord()) {
            return TypeKind.RECORD;
        }
        return type.isEnum() ? TypeKind.ENUM : TypeKind.CLASS;
    }

    private Set<String> references() {
        String outermost = outermost(type.getBinaryName());
        Set<String> names = new HashSet<>();
        for (ASTClassType reference : type.descendants(ASTClassType.class).crossFindBoundaries()) {
            if (belongsToThisType(reference) && !isPartOfAnnotationOrName(reference)) {
                nameOf(reference)
                        .filter(name -> !isStandard(name))
                        .filter(name -> !outermost(name).equals(outermost))
                        .ifPresent(names::add);
            }
        }
        return names;
    }

    /** Lo que nombra un tipo anidado cuenta para él, no para el que lo contiene. */
    private boolean belongsToThisType(ASTClassType reference) {
        return reference
                        .ancestors(ASTTypeDeclaration.class)
                        .filter(owner -> !owner.isAnonymous())
                        .first()
                == type;
    }

    private static boolean isPartOfAnnotationOrName(ASTClassType reference) {
        return reference.getParent() instanceof ASTClassType
                || reference.ancestors(ASTAnnotation.class).nonEmpty();
    }

    private Set<String> createdCollaborators() {
        Stream<ASTExpression> fromConstructors =
                type.getDeclarations(ASTConstructorDeclaration.class)
                        .descendants(ASTAssignmentExpression.class)
                        .toStream()
                        .filter(assignment -> isOwnField(assignment.getLeftOperand()))
                        .map(ASTAssignmentExpression::getRightOperand);
        Stream<ASTExpression> fromFields =
                type.getDeclarations(ASTFieldDeclaration.class)
                        .filter(field -> !field.isStatic())
                        .children(ASTVariableDeclarator.class)
                        .toStream()
                        .map(ASTVariableDeclarator::getInitializer);
        Set<String> names = new HashSet<>();
        Stream.concat(fromConstructors, fromFields)
                .filter(ASTConstructorCall.class::isInstance)
                .map(value -> ((ASTConstructorCall) value).getTypeNode())
                .flatMap(created -> nameOf(created).stream())
                .filter(name -> !isStandard(name))
                .forEach(names::add);
        return names;
    }

    private List<MethodModel> methods() {
        return type.getDeclarations(ASTMethodDeclaration.class)
                .toList(method -> new MethodReader(method, this::isOwnField).read());
    }

    private boolean isOwnField(ASTExpression expression) {
        return expression instanceof ASTNamedReferenceExpr reference
                && reference.getReferencedSym() instanceof JFieldSymbol field
                && !field.isStatic()
                && field.getEnclosingClass().equals(type.getSymbol());
    }

    private static Optional<String> nameOf(ASTClassType node) {
        JTypeDeclSymbol symbol = node.getTypeMirror().getSymbol();
        return symbol instanceof JClassSymbol classSymbol
                ? Optional.of(classSymbol.getBinaryName())
                : Optional.empty();
    }

    private static boolean isStandard(String name) {
        return STANDARD_LIBRARY.stream().anyMatch(name::startsWith);
    }

    private static String outermost(String binaryName) {
        int nested = binaryName.indexOf('$');
        return nested < 0 ? binaryName : binaryName.substring(0, nested);
    }
}
