package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.util.List;
import java.util.Set;

/**
 * Un método o un constructor.
 *
 * @param name nombre
 * @param parameters parámetros
 * @param returnType nombre completo del tipo que devuelve; solo el simple si no se importa
 * @param line línea
 * @param isStatic si es de clase
 * @param isPublic si es público
 * @param isOverride si redefine un método heredado, que es quien fija sus parámetros
 * @param isAccessor si solo lee o asigna un atributo propio
 * @param body qué hace su cuerpo
 * @param lines cantidad de líneas, de la firma al final
 * @param complexity complejidad ciclomática; cero si no tiene cuerpo
 * @param usage lo que usa
 */
public record MethodModel(
        String name,
        List<ParameterModel> parameters,
        String returnType,
        int line,
        boolean isStatic,
        boolean isPublic,
        boolean isOverride,
        boolean isAccessor,
        Body body,
        int lines,
        int complexity,
        Usage usage) {

    private static final Set<String> OBJECT_METHODS =
            Set.of("equals/1", "hashCode/0", "toString/0");

    public MethodModel {
        parameters = List.copyOf(parameters);
    }

    /** Forma en que lo nombra quien lo llama. */
    public String callName() {
        return name + "/" + parameters.size();
    }

    /** Indica si es {@code equals}, {@code hashCode} o {@code toString}. */
    public boolean isObjectMethod() {
        return OBJECT_METHODS.contains(callName());
    }

    /** Indica si tiene el mismo nombre y parámetros que otro. */
    public boolean hasSameSignature(MethodModel other) {
        return name.equals(other.name) && parameterTypes().equals(other.parameterTypes());
    }

    private List<String> parameterTypes() {
        return parameters.stream().map(ParameterModel::type).toList();
    }
}
