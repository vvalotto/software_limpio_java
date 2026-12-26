package io.github.vvalotto.softwarelimpio.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Hallazgos ya conocidos de un proyecto, para informar solo los nuevos.
 *
 * <p>Un hallazgo se reconoce por la verificación, el archivo, el mensaje y el texto de la línea, no
 * por su número: agregar código más arriba no lo convierte en nuevo. Si el mensaje cambia, por
 * ejemplo porque la complejidad subió de 12 a 14, vuelve a informarse.
 */
public final class Baseline {

    private static final int VERSION = 1;
    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final Path file;
    private final Map<Entry, Integer> counts;

    private Baseline(Path file, Map<Entry, Integer> counts) {
        this.file = file;
        this.counts = counts;
    }

    /** Arma la línea de base de un archivo con los hallazgos dados. */
    public static Baseline of(List<Finding> findings, Path file) {
        Map<Entry, Integer> counts = new HashMap<>();
        SourceLines lines = new SourceLines();
        for (Finding finding : findings) {
            counts.merge(entry(finding, file, lines), 1, Integer::sum);
        }
        return new Baseline(file, counts);
    }

    /** Lee una línea de base guardada. */
    public static Baseline load(Path file) throws IOException {
        JsonNode root;
        try {
            root = MAPPER.readTree(Files.readString(file));
        } catch (JsonProcessingException e) {
            throw new ConfigException(file + ": " + e.getOriginalMessage(), e);
        }
        if (root.path("version").asInt() != VERSION || !root.path("findings").isArray()) {
            throw new ConfigException(file + ": no es una línea de base válida");
        }
        Map<Entry, Integer> counts = new HashMap<>();
        for (JsonNode node : root.get("findings")) {
            counts.merge(
                    new Entry(
                            node.path("file").asText(),
                            node.path("check").asText(),
                            node.path("message").asText(),
                            node.path("code").asText()),
                    node.path("count").asInt(1),
                    Integer::sum);
        }
        return new Baseline(file, counts);
    }

    /** Guarda la línea de base, siempre en el mismo orden para que los cambios se lean bien. */
    public void save() throws IOException {
        ObjectNode root = MAPPER.createObjectNode().put("version", VERSION);
        ArrayNode findings = root.putArray("findings");
        new TreeMap<>(counts)
                .forEach((entry, count) ->
                        findings.addObject()
                                .put("file", entry.file())
                                .put("check", entry.check())
                                .put("message", entry.message())
                                .put("code", entry.code())
                                .put("count", count));
        Files.writeString(file, MAPPER.writeValueAsString(root) + "\n");
    }

    /** Devuelve los hallazgos que no están en la línea de base. */
    public List<Finding> fresh(List<Finding> findings) {
        Map<Entry, Integer> pending = new HashMap<>(counts);
        SourceLines lines = new SourceLines();
        List<Finding> fresh = new ArrayList<>();
        for (Finding finding : findings) {
            Entry entry = entry(finding, file, lines);
            int left = pending.getOrDefault(entry, 0);
            if (left > 0) {
                pending.put(entry, left - 1);
            } else {
                fresh.add(finding);
            }
        }
        return fresh;
    }

    private static Entry entry(Finding finding, Path baseline, SourceLines lines) {
        Path root = baseline.toAbsolutePath().normalize().getParent();
        Path source = finding.file().toAbsolutePath().normalize();
        return new Entry(
                root.relativize(source).toString().replace('\\', '/'),
                finding.check(),
                finding.message(),
                lines.text(source, finding.line()));
    }

    private record Entry(String file, String check, String message, String code)
            implements Comparable<Entry> {

        private static final Comparator<Entry> ORDER =
                Comparator.comparing(Entry::file)
                        .thenComparing(Entry::check)
                        .thenComparing(Entry::message)
                        .thenComparing(Entry::code);

        @Override
        public int compareTo(Entry other) {
            return ORDER.compare(this, other);
        }
    }

    /** Lee cada archivo una sola vez. */
    private static final class SourceLines {

        private final Map<Path, List<String>> files = new HashMap<>();

        String text(Path file, int line) {
            List<String> lines = files.computeIfAbsent(file, SourceLines::read);
            return line >= 1 && line <= lines.size() ? lines.get(line - 1).strip() : "";
        }

        private static List<String> read(Path file) {
            try {
                return new String(Files.readAllBytes(file), StandardCharsets.UTF_8)
                        .lines()
                        .toList();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
