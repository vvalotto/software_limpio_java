package io.github.vvalotto.softwarelimpio.architectanalyst.model;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/** El proyecto como un conjunto de paquetes que dependen unos de otros. */
public final class ProjectModel {

    private final Map<String, PackageModel> packages;
    private final List<ModuleModel> modules;

    /** Arma el modelo a partir de los tipos de primer nivel. */
    public ProjectModel(List<TypeModel> types, List<ModuleModel> modules) {
        this.modules = List.copyOf(modules);
        Map<String, List<TypeModel>> byPackage =
                types.stream().collect(Collectors.groupingBy(TypeModel::packageName));
        Map<String, Set<String>> dependencies = new TreeMap<>();
        Map<String, Set<String>> dependents = new TreeMap<>();
        for (String name : byPackage.keySet()) {
            dependencies.put(name, new TreeSet<>());
            dependents.put(name, new TreeSet<>());
        }
        for (TypeModel type : types) {
            for (String dependency : type.dependencies()) {
                String target = TypeModel.packageOf(dependency);
                if (!target.equals(type.packageName())) {
                    dependencies.get(type.packageName()).add(target);
                    dependents.get(target).add(type.packageName());
                }
            }
        }
        this.packages =
                byPackage.entrySet().stream()
                        .map(entry ->
                                new PackageModel(
                                        entry.getKey(),
                                        entry.getValue(),
                                        dependencies.get(entry.getKey()),
                                        dependents.get(entry.getKey())))
                        .collect(
                                Collectors.toMap(
                                        PackageModel::name,
                                        Function.identity(),
                                        (a, b) -> a,
                                        TreeMap::new));
    }

    /** Paquetes, por orden alfabético. */
    public List<PackageModel> packages() {
        return List.copyOf(packages.values());
    }

    /** Un paquete por su nombre. */
    public PackageModel packageNamed(String name) {
        return packages.get(name);
    }

    /** Módulos analizados. */
    public List<ModuleModel> modules() {
        return modules;
    }
}
