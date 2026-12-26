package io.github.vvalotto.softwarelimpio.core;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/** Sección de un agente en la configuración, con sus valores validados. */
public final class ConfigSection {

    private final String agent;
    private final JsonNode section;
    private final Set<String> known = new HashSet<>();

    private ConfigSection(String agent, JsonNode section) {
        this.agent = agent;
        this.section = section;
    }

    /** Lee la sección de un agente; si no está, queda vacía. */
    public static ConfigSection load(Path file, String agent) throws IOException {
        return new ConfigSection(agent, ConfigFile.readSection(file, agent));
    }

    /** Entero mayor que cero. */
    public int positiveInt(String key, int defaultValue) {
        return read(key, defaultValue, value -> toPositiveInt(key, value));
    }

    /** Verdadero o falso. */
    public boolean flag(String key, boolean defaultValue) {
        return read(key, defaultValue, value -> toFlag(key, value));
    }

    /** Lista de textos. */
    public List<String> strings(String key, List<String> defaultValue) {
        return read(key, defaultValue, value -> toStrings(key, value));
    }

    /** Verificaciones activadas o desactivadas en la subsección {@code checks}. */
    public Map<String, Boolean> checks() {
        return read("checks", Map.of(), this::toChecks);
    }

    /** Claves presentes que nadie leyó. Se consulta después de leer todas las demás. */
    public Set<String> unknownKeys() {
        Set<String> unknown = new TreeSet<>();
        section.fieldNames().forEachRemaining(unknown::add);
        unknown.removeAll(known);
        return unknown;
    }

    private <T> T read(String key, T defaultValue, Function<JsonNode, T> convert) {
        known.add(key);
        return section.has(key) ? convert.apply(section.get(key)) : defaultValue;
    }

    private int toPositiveInt(String key, JsonNode value) {
        if (!value.canConvertToInt() || !value.isIntegralNumber() || value.intValue() < 1) {
            throw invalid(key, "un entero mayor que cero", value);
        }
        return value.intValue();
    }

    private boolean toFlag(String key, JsonNode value) {
        if (!value.isBoolean()) {
            throw invalid(key, "true o false", value);
        }
        return value.booleanValue();
    }

    private List<String> toStrings(String key, JsonNode value) {
        if (!value.isArray() || !value.valueStream().allMatch(JsonNode::isTextual)) {
            throw invalid(key, "una lista de textos", value);
        }
        return value.valueStream().map(JsonNode::textValue).toList();
    }

    private Map<String, Boolean> toChecks(JsonNode value) {
        if (!value.isObject()) {
            throw invalid("checks", "una sección", value);
        }
        Map<String, Boolean> checks = new HashMap<>();
        for (Map.Entry<String, JsonNode> check : value.properties()) {
            checks.put(check.getKey(), toFlag("checks." + check.getKey(), check.getValue()));
        }
        return checks;
    }

    private ConfigException invalid(String key, String expected, JsonNode value) {
        return new ConfigException(
                "[" + agent + "] " + key + " debe ser " + expected + ", pero es " + value);
    }
}
