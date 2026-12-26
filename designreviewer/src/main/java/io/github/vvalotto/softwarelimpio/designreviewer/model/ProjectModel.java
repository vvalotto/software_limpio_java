package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Los tipos del proyecto analizado. */
public final class ProjectModel {

    private final List<TypeModel> types;
    private final Map<String, TypeModel> byName;

    /** Crea el modelo con los tipos leídos. */
    public ProjectModel(List<TypeModel> types) {
        this.types = types.stream().sorted(Comparator.comparing(TypeModel::name)).toList();
        this.byName =
                types.stream()
                        .collect(
                                Collectors.toMap(
                                        TypeModel::name, Function.identity(), (a, b) -> a));
    }

    /** Todos los tipos, ordenados por nombre. */
    public List<TypeModel> types() {
        return types;
    }

    /**
     * Busca un tipo que otro nombra; vacío si no es del proyecto.
     *
     * <p>De un tipo que no se importa solo se conoce el nombre simple. En ese caso se busca en el
     * paquete de quien lo nombra y, si no está, entre todos, siempre que no haya dos iguales.
     */
    public Optional<TypeModel> find(String name, TypeModel from) {
        if (name.contains(".")) {
            return Optional.ofNullable(byName.get(name));
        }
        TypeModel neighbor = byName.get(from.packagePrefix() + name);
        if (neighbor != null) {
            return Optional.of(neighbor);
        }
        List<TypeModel> candidates =
                types.stream().filter(type -> type.simpleName().equals(name)).toList();
        return candidates.size() == 1 ? Optional.of(candidates.get(0)) : Optional.empty();
    }

    /** Ancestros que son del proyecto, del más cercano al más lejano. */
    public List<TypeModel> ancestors(TypeModel type) {
        List<TypeModel> ancestors = new ArrayList<>();
        Optional<TypeModel> parent = parentOf(type);
        while (parent.isPresent() && !ancestors.contains(parent.get())) {
            ancestors.add(parent.get());
            parent = parentOf(parent.get());
        }
        return ancestors;
    }

    private Optional<TypeModel> parentOf(TypeModel type) {
        return type.superclass().flatMap(name -> find(name, type));
    }
}
