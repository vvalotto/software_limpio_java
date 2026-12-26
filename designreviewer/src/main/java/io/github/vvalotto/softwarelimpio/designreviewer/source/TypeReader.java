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
import net.sourceforge.pmd.lang.java.ast.ASTImportDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTMethodDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTPermitsList;
import net.sourceforge.pmd.lang.java.ast.ASTRecordComponent;
import net.sourceforge.pmd.lang.java.ast.ASTRecordComponentList;
import net.sourceforge.pmd.lang.java.ast.ASTTypeDeclaration;
import net.sourceforge.pmd.lang.java.ast.ASTVariableDeclarator;
import net.sourceforge.pmd.lang.java.ast.ASTVariableId;
import net.sourceforge.pmd.lang.java.symbols.JFieldSymbol;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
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
                Lines.of(type),
                Optional.ofNullable(type.getSuperClassTypeNode()).flatMap(TypeNames::of),
                interfaces(),
                references(),
                createdCollaborators(),
                importedPackages(),
                attributes(),
                constructors(),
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

    private Set<String> interfaces() {
        return type.getSuperInterfaceTypeNodes()
                .toStream()
                .map(TypeNames::ofOrText)
                .collect(Collectors.toSet());
    }

    private Set<String> references() {
        String outermost = outermost(type.getBinaryName());
        Set<String> names = new HashSet<>();
        for (ASTClassType reference : type.descendants(ASTClassType.class).crossFindBoundaries()) {
            if (belongsToThisType(reference) && !isNotADependency(reference)) {
                TypeNames.of(reference)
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

    /** Una interfaz sellada tiene que nombrar a quienes la implementan: no es una elección. */
    private static boolean isNotADependency(ASTClassType reference) {
        return reference.getParent() instanceof ASTClassType
                || reference.getParent() instanceof ASTPermitsList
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
                .flatMap(created -> TypeNames.of(created).stream())
                .filter(name -> !isStandard(name))
                .forEach(names::add);
        return names;
    }

    private Set<String> importedPackages() {
        return type.getRoot()
                .children(ASTImportDeclaration.class)
                .toStream()
                .map(TypeReader::packageOf)
                .collect(Collectors.toSet());
    }

    /** En un {@code import static}, o de un tipo anidado, el nombre incluye la clase. */
    private static String packageOf(ASTImportDeclaration imported) {
        return Stream.of(imported.getPackageName().split("\\."))
                .takeWhile(segment -> !Character.isUpperCase(segment.charAt(0)))
                .collect(Collectors.joining("."));
    }

    private Map<String, String> attributes() {
        Map<String, String> attributes = new HashMap<>();
        for (ASTRecordComponent component :
                type.children(ASTRecordComponentList.class).children(ASTRecordComponent.class)) {
            attributes.put(
                    component.getVarId().getName(), TypeNames.ofOrText(component.getTypeNode()));
        }
        for (ASTFieldDeclaration field : type.getDeclarations(ASTFieldDeclaration.class)) {
            for (ASTVariableId id : field.getVarIds()) {
                attributes.put(id.getName(), TypeNames.ofOrText(field.getTypeNode()));
            }
        }
        return attributes;
    }

    private List<MethodModel> constructors() {
        return type.getDeclarations(ASTConstructorDeclaration.class)
                .toList(constructor -> new MethodReader(constructor, this::isOwnField).read());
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

    private static boolean isStandard(String name) {
        return STANDARD_LIBRARY.stream().anyMatch(name::startsWith);
    }

    private static String outermost(String binaryName) {
        int nested = binaryName.indexOf('$');
        return nested < 0 ? binaryName : binaryName.substring(0, nested);
    }
}
