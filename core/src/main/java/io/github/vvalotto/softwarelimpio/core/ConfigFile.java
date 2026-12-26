package io.github.vvalotto.softwarelimpio.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.dataformat.toml.TomlMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Acceso al archivo {@code softwarelimpio.toml}. */
public final class ConfigFile {

    /** Nombre del archivo de configuración. */
    public static final String NAME = "softwarelimpio.toml";

    private ConfigFile() {}

    /** Busca el archivo en la carpeta dada y en las que la contienen. */
    public static Optional<Path> findFrom(Path start) {
        return findFrom(start, NAME);
    }

    /** Busca un archivo por su nombre en la carpeta dada y en las que la contienen. */
    public static Optional<Path> findFrom(Path start, String name) {
        Path directory = start.toAbsolutePath().normalize();
        while (directory != null) {
            Path candidate = directory.resolve(name);
            if (Files.isRegularFile(candidate)) {
                return Optional.of(candidate);
            }
            directory = directory.getParent();
        }
        return Optional.empty();
    }

    /** Lee la sección de un agente; si no está, devuelve una sección vacía. */
    public static JsonNode readSection(Path file, String agent) throws IOException {
        try {
            JsonNode section = new TomlMapper().readTree(Files.readString(file)).path(agent);
            if (section.isMissingNode()) {
                return JsonNodeFactory.instance.objectNode();
            }
            if (!section.isObject()) {
                throw new ConfigException(file + ": [" + agent + "] debe ser una sección");
            }
            return section;
        } catch (JsonProcessingException e) {
            throw new ConfigException(file + ": " + e.getOriginalMessage(), e);
        }
    }
}
