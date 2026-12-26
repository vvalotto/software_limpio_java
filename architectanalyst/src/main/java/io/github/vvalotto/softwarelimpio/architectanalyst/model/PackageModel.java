package io.github.vvalotto.softwarelimpio.architectanalyst.model;

import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Un paquete del proyecto.
 *
 * @param name nombre completo
 * @param types tipos de primer nivel que contiene
 * @param dependencies otros paquetes del proyecto que usa
 * @param dependents otros paquetes del proyecto que lo usan
 */
public record PackageModel(
        String name, List<TypeModel> types, Set<String> dependencies, Set<String> dependents) {

    public PackageModel {
        types = List.copyOf(types);
        dependencies = Set.copyOf(dependencies);
        dependents = Set.copyOf(dependents);
    }

    /** Ce: cantidad de paquetes que usa. */
    public int efferent() {
        return dependencies.size();
    }

    /** Ca: cantidad de paquetes que lo usan. */
    public int afferent() {
        return dependents.size();
    }

    /** I = Ce / (Ca + Ce); vacío si no se relaciona con ningún otro paquete. */
    public OptionalDouble instability() {
        int total = afferent() + efferent();
        return total == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) efferent() / total);
    }

    /** A = tipos abstractos / tipos. */
    public double abstractness() {
        return (double) abstractTypes() / types.size();
    }

    /** Cantidad de interfaces y clases abstractas. */
    public long abstractTypes() {
        return types.stream().filter(TypeModel::isAbstract).count();
    }

    /** R: dependencias entre los tipos del paquete. */
    public long relations() {
        return types.stream()
                .flatMap(type -> type.dependencies().stream())
                .filter(dependency -> TypeModel.packageOf(dependency).equals(name))
                .count();
    }
}
