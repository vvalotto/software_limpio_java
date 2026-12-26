package io.github.vvalotto.softwarelimpio.architectanalyst.history;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.github.vvalotto.softwarelimpio.core.ConfigException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Archivo de texto con una corrida por línea, en JSON. */
public final class History {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Path file;

    /** Abre el historial; el archivo se crea al guardar la primera corrida. */
    public History(Path file) {
        this.file = file;
    }

    /** Agrega una corrida. */
    public void append(Snapshot snapshot) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(
                file,
                MAPPER.writeValueAsString(snapshot) + "\n",
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
    }

    /**
     * Última corrida sobre las mismas rutas.
     *
     * <p>Si se indica un sprint, es la última de otro sprint: repetir el análisis dentro del mismo
     * no borra la comparación con el anterior. Si no hay ninguna, sirve una sin sprint.
     */
    public Optional<Snapshot> previous(String sprint, List<String> targets) throws IOException {
        List<Snapshot> comparable =
                read().stream().filter(snapshot -> snapshot.targets().equals(targets)).toList();
        if (sprint == null) {
            return last(comparable, snapshot -> true);
        }
        return last(
                        comparable,
                        snapshot -> snapshot.sprint() != null && !snapshot.sprint().equals(sprint))
                .or(() -> last(comparable, snapshot -> snapshot.sprint() == null));
    }

    private static Optional<Snapshot> last(
            List<Snapshot> snapshots, Predicate<Snapshot> condition) {
        return snapshots.stream().filter(condition).reduce((first, second) -> second);
    }

    private List<Snapshot> read() throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        List<Snapshot> snapshots = new ArrayList<>();
        List<String> lines = Files.readAllLines(file);
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            try {
                snapshots.add(MAPPER.readValue(lines.get(i), Snapshot.class));
            } catch (JsonProcessingException e) {
                throw new ConfigException(
                        "%s, línea %d: no es una corrida válida".formatted(file, i + 1), e);
            }
        }
        return snapshots;
    }
}
