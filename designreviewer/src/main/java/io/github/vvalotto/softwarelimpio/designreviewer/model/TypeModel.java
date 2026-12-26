package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Un tipo del proyecto.
 *
 * @param name nombre completo
 * @param simpleName nombre sin el paquete
 * @param kind clase de tipo
 * @param isAbstract si es abstracto
 * @param file archivo
 * @param line línea
 * @param lines cantidad de líneas
 * @param superclass clase que extiende; solo el nombre simple si no se importa
 * @param interfaces interfaces que declara; solo el nombre simple si no se importan
 * @param references tipos que nombra, sin contar los propios ni los de la biblioteca estándar
 * @param createdCollaborators tipos que crea y guarda en sus atributos al construirse
 * @param importedPackages paquetes de los que importa su archivo
 * @param attributes atributos o componentes, con su tipo
 * @param constructors constructores
 * @param methods métodos, sin constructores
 */
public record TypeModel(
        String name,
        String simpleName,
        TypeKind kind,
        boolean isAbstract,
        Path file,
        int line,
        int lines,
        Optional<String> superclass,
        Set<String> interfaces,
        Set<String> references,
        Set<String> createdCollaborators,
        Set<String> importedPackages,
        Map<String, String> attributes,
        List<MethodModel> constructors,
        List<MethodModel> methods) {

    public TypeModel {
        interfaces = Set.copyOf(interfaces);
        references = Set.copyOf(references);
        createdCollaborators = Set.copyOf(createdCollaborators);
        importedPackages = Set.copyOf(importedPackages);
        attributes = Map.copyOf(attributes);
        constructors = List.copyOf(constructors);
        methods = List.copyOf(methods);
    }

    /** Constructores y métodos. */
    public List<MethodModel> executables() {
        return Stream.concat(constructors.stream(), methods.stream()).toList();
    }

    /** Nombre de un método con el de su tipo, para los mensajes. */
    public String nameOf(MethodModel method) {
        return simpleName + "." + method.name();
    }

    /** Paquete seguido de un punto, o vacío si no tiene. */
    String packagePrefix() {
        return name.substring(0, name.lastIndexOf('.') + 1);
    }
}
