package io.github.vvalotto.softwarelimpio.architectanalyst.model;

import java.util.Set;

/**
 * Un tipo de primer nivel. Incluye lo que usan sus tipos internos.
 *
 * @param name nombre completo
 * @param isAbstract si es una interfaz o una clase abstracta
 * @param dependencies otros tipos del proyecto que usa
 */
public record TypeModel(String name, boolean isAbstract, Set<String> dependencies) {

    public TypeModel {
        dependencies = Set.copyOf(dependencies);
    }

    /** Nombre sin el paquete. */
    public String simpleName() {
        return name.substring(name.lastIndexOf('.') + 1);
    }

    /** Paquete al que pertenece. */
    public String packageName() {
        return packageOf(name);
    }

    /** Paquete de un tipo, a partir de su nombre completo. */
    public static String packageOf(String type) {
        return type.contains(".") ? type.substring(0, type.lastIndexOf('.')) : "(sin paquete)";
    }
}
