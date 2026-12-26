package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.util.List;
import java.util.Set;

/**
 * Un método.
 *
 * @param name nombre
 * @param parameterTypes nombre simple del tipo de cada parámetro
 * @param line línea
 * @param isStatic si es de clase
 * @param isAccessor si solo lee o asigna un atributo propio
 * @param body qué hace su cuerpo
 * @param fields atributos de instancia propios que usa
 * @param calls métodos de su mismo objeto que llama, como {@code nombre/cantidad de argumentos}
 */
public record MethodModel(
        String name,
        List<String> parameterTypes,
        int line,
        boolean isStatic,
        boolean isAccessor,
        Body body,
        Set<String> fields,
        Set<String> calls) {

    public MethodModel {
        parameterTypes = List.copyOf(parameterTypes);
        fields = Set.copyOf(fields);
        calls = Set.copyOf(calls);
    }

    /** Forma en que lo nombra quien lo llama. */
    public String callName() {
        return name + "/" + parameterTypes.size();
    }

    /** Indica si tiene el mismo nombre y parámetros que otro. */
    public boolean hasSameSignature(MethodModel other) {
        return name.equals(other.name) && parameterTypes.equals(other.parameterTypes);
    }
}
