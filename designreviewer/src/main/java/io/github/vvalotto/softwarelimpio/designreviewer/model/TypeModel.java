package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Un tipo del proyecto.
 *
 * @param name nombre completo
 * @param simpleName nombre sin el paquete
 * @param kind clase de tipo
 * @param isAbstract si es abstracto
 * @param file archivo
 * @param line línea
 * @param superclass clase que extiende; solo el nombre simple si no se importa
 * @param references tipos que nombra, sin contar los propios ni los de la biblioteca estándar
 * @param createdCollaborators tipos que crea y guarda en sus atributos al construirse
 * @param methods métodos, sin constructores
 */
public record TypeModel(
        String name,
        String simpleName,
        TypeKind kind,
        boolean isAbstract,
        Path file,
        int line,
        Optional<String> superclass,
        Set<String> references,
        Set<String> createdCollaborators,
        List<MethodModel> methods) {

    public TypeModel {
        references = Set.copyOf(references);
        createdCollaborators = Set.copyOf(createdCollaborators);
        methods = List.copyOf(methods);
    }

    /** Paquete seguido de un punto, o vacío si no tiene. */
    String packagePrefix() {
        return name.substring(0, name.lastIndexOf('.') + 1);
    }
}
