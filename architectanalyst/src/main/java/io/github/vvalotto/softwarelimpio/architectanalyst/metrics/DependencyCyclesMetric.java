package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectAnalystConfig;
import io.github.vvalotto.softwarelimpio.architectanalyst.ArchitectureMetric;
import io.github.vvalotto.softwarelimpio.architectanalyst.MetricResult;
import io.github.vvalotto.softwarelimpio.architectanalyst.Reading;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.PackageModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;
import io.github.vvalotto.softwarelimpio.architectanalyst.model.TypeModel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/** Grupos de paquetes que dependen unos de otros en círculo. */
public final class DependencyCyclesMetric implements ArchitectureMetric {

    @Override
    public String id() {
        return "dependency_cycles";
    }

    @Override
    public List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config) {
        List<MetricResult> results = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (PackageModel each : project.packages()) {
            if (seen.contains(each.name())) {
                continue;
            }
            Set<String> group = reachable(each, project, PackageModel::dependencies);
            group.retainAll(reachable(each, project, PackageModel::dependents));
            if (group.contains(each.name())) {
                seen.addAll(group);
                results.add(cycle(each, group, project));
            }
        }
        results.add(
                Reading.of(id(), "DependencyCycles", MetricResult.PROJECT, results.size())
                        .atMost(0)
                        .asTotal()
                        .say("Ciclos entre paquetes: %d", results.size()));
        return results;
    }

    /** Paquetes a los que se llega desde otro. Lo incluye solo si hay un camino de vuelta. */
    private static Set<String> reachable(
            PackageModel start,
            ProjectModel project,
            Function<PackageModel, Set<String>> neighbours) {
        Set<String> found = new TreeSet<>();
        Deque<String> pending = new ArrayDeque<>(neighbours.apply(start));
        while (!pending.isEmpty()) {
            String next = pending.pop();
            if (found.add(next)) {
                pending.addAll(neighbours.apply(project.packageNamed(next)));
            }
        }
        return found;
    }

    private MetricResult cycle(PackageModel first, Set<String> group, ProjectModel project) {
        return Reading.of(id(), "DependencyCycle", first.name(), group.size())
                .atMost(0)
                .criticalAbove(0)
                .say(
                        "Ciclo entre %d paquetes: %s. Por ejemplo: %s",
                        group.size(), String.join(", ", group), shortest(first, project));
    }

    /** El camino más corto que sale de un paquete y vuelve a él, con una clase de cada paso. */
    private static String shortest(PackageModel first, ProjectModel project) {
        Map<String, String> cameFrom = new HashMap<>();
        Deque<String> pending = new ArrayDeque<>(List.of(first.name()));
        while (!cameFrom.containsKey(first.name())) {
            String current = pending.remove();
            project.packageNamed(current).dependencies().stream()
                    .sorted()
                    .filter(next -> cameFrom.putIfAbsent(next, current) == null)
                    .forEach(pending::add);
        }
        List<String> steps = new ArrayList<>();
        String to = first.name();
        do {
            String from = cameFrom.get(to);
            steps.add(0, step(project.packageNamed(from), to));
            to = from;
        } while (!to.equals(first.name()));
        return String.join("; ", steps);
    }

    private static String step(PackageModel from, String to) {
        return from.types().stream()
                .flatMap(type ->
                        type.dependencies().stream()
                                .filter(name -> TypeModel.packageOf(name).equals(to))
                                .map(name -> type.name() + " usa " + name))
                .sorted()
                .findFirst()
                .orElseThrow();
    }
}
