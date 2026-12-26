package io.github.vvalotto.softwarelimpio.architectanalyst.bytecode;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;

import io.github.vvalotto.softwarelimpio.architectanalyst.model.ModuleModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.TypeModel;
import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.BuildModule;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Arma el modelo del proyecto con las clases compiladas de los archivos fuente pedidos. */
public final class ProjectReader {

    private final List<TypeModel> types = new ArrayList<>();
    private final List<ModuleModel> modules = new ArrayList<>();
    private final List<AnalysisFailure> failures = new ArrayList<>();

    private ProjectReader() {}

    /**
     * Lo que se pudo leer.
     *
     * @param project modelo del proyecto
     * @param failures lo que falta compilar
     */
    public record Result(ProjectModel project, List<AnalysisFailure> failures) {}

    /** Lee las clases de los archivos; las que no vienen de ellos no forman parte del modelo. */
    public static Result read(List<Path> sources) {
        // Las bibliotecas no se analizan: no hace falta buscarlas en nuestro classpath.
        ArchConfiguration.get().setResolveMissingDependenciesFromClassPath(false);
        ProjectReader reader = new ProjectReader();
        Map<BuildModule, List<Path>> byModule = new LinkedHashMap<>();
        for (Path source : sources) {
            if (source.endsWith("package-info.java")) {
                continue;
            }
            BuildModule.of(source)
                    .ifPresentOrElse(
                            module ->
                                    byModule.computeIfAbsent(module, key -> new ArrayList<>())
                                            .add(source),
                            () ->
                                    reader.fail(
                                            source,
                                            "No está en src/main/java, así que no se sabe dónde"
                                                    + " están sus clases compiladas"));
        }
        List<JavaClass> compiled = new ArrayList<>();
        byModule.forEach((module, files) -> compiled.addAll(reader.readModule(module, files)));
        reader.addTypes(compiled);
        return new Result(new ProjectModel(reader.types, reader.modules), reader.failures);
    }

    private void fail(Path file, String message) {
        failures.add(new AnalysisFailure("compilación", Optional.of(file), message));
    }

    private List<JavaClass> readModule(BuildModule module, List<Path> sources) {
        Map<Path, List<JavaClass>> bySource =
                module.classes()
                        .map(folder ->
                                new ClassFileImporter()
                                        .importPath(folder).stream()
                                                .filter(type -> sourceOf(type).isPresent())
                                                .collect(
                                                        Collectors.groupingBy(type ->
                                                                sourceOf(type).orElseThrow())))
                        .orElse(Map.of());
        List<JavaClass> compiled = new ArrayList<>();
        List<Path> pending = new ArrayList<>();
        Instant latest = Instant.MIN;
        for (Path source : sources) {
            List<JavaClass> own = bySource.getOrDefault(module.relativize(source), List.of());
            Instant changed = modified(source);
            if (own.isEmpty()
                    || own.stream().anyMatch(type -> compiledAt(type).isBefore(changed))) {
                pending.add(source);
                continue;
            }
            for (JavaClass type : own) {
                Instant time = compiledAt(type);
                latest = time.isAfter(latest) ? time : latest;
            }
            compiled.addAll(own);
        }
        if (pending.isEmpty()) {
            modules.add(new ModuleModel(module.root(), latest));
        } else {
            fail(
                    module.root(),
                    ("Archivos sin compilar o que cambiaron después: %d, por ejemplo %s."
                                    + " Compilá el proyecto")
                            .formatted(pending.size(), pending.get(0).getFileName()));
        }
        return compiled;
    }

    /** Une cada tipo de primer nivel con los que están declarados adentro. */
    private void addTypes(Collection<JavaClass> compiled) {
        Map<String, List<JavaClass>> byTopLevel =
                compiled.stream()
                        .collect(
                                Collectors.groupingBy(
                                        type -> topLevel(type.getName()),
                                        TreeMap::new,
                                        Collectors.toList()));
        byTopLevel.forEach((name, parts) -> {
            Set<String> dependencies = new HashSet<>();
            for (JavaClass part : parts) {
                part.getDirectDependenciesFromSelf().stream()
                        .map(dependency ->
                                topLevel(
                                        dependency
                                                .getTargetClass()
                                                .getBaseComponentType()
                                                .getName()))
                        .filter(byTopLevel::containsKey)
                        .forEach(dependencies::add);
            }
            dependencies.remove(name);
            types.add(
                    new TypeModel(
                            name,
                            parts.stream()
                                    .filter(part -> part.getName().equals(name))
                                    .anyMatch(ProjectReader::isAbstract),
                            dependencies));
        });
    }

    private static boolean isAbstract(JavaClass type) {
        return type.isInterface() || type.getModifiers().contains(JavaModifier.ABSTRACT);
    }

    private static String topLevel(String name) {
        int nested = name.indexOf('$', name.lastIndexOf('.') + 2);
        return nested < 0 ? name : name.substring(0, nested);
    }

    private static Optional<Path> sourceOf(JavaClass type) {
        return type.getSource()
                .flatMap(source -> source.getFileName())
                .map(file -> Path.of(type.getPackageName().replace('.', '/'), file));
    }

    private static Instant compiledAt(JavaClass type) {
        return modified(Path.of(type.getSource().orElseThrow().getUri()));
    }

    private static Instant modified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
