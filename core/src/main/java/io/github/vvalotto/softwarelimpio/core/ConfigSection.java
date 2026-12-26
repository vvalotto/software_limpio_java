package io.github.vvalotto.softwarelimpio.core;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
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

    /** Número entre cero y un máximo. */
    public double decimal(String key, double defaultValue, double max) {
        return read(key, defaultValue, value -> toDecimal(key, value, max));
    }

    /** Texto, si está. */
    public Optional<String> text(String key) {
        return read(key, Optional.empty(), value -> Optional.of(toText(key, value)));
    }

    /** Verdadero o falso. */
    public boolean flag(String key, boolean defaultValue) {
        return read(key, defaultValue, value -> toFlag(key, value));
    }

    /** Lista de textos. */
    public List<String> strings(String key, List<String> defaultValue) {
        return read(key, defaultValue, value -> toStrings(key, value));
    }

    /** Subsección con un texto por clave, en el orden del archivo. */
    public Map<String, String> texts(String key) {
        return read(key, Map.of(), value -> toMap(key, value, this::toText));
    }

    /** Subsección con una lista de textos por clave, en el orden del archivo. */
    public Map<String, List<String>> textLists(String key) {
        return read(key, Map.of(), value -> toMap(key, value, this::toStrings));
    }

    /** Verificaciones activadas o desactivadas en la subsección {@code checks}. */
    public Map<String, Boolean> checks() {
        return read("checks", Map.of(), value -> toMap("checks", value, this::toFlag));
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

    private double toDecimal(String key, JsonNode value, double max) {
        if (!value.isNumber() || value.doubleValue() < 0 || value.doubleValue() > max) {
            throw invalid(key, "un número entre 0 y " + max, value);
        }
        return value.doubleValue();
    }

    private String toText(String key, JsonNode value) {
        if (!value.isTextual()) {
            throw invalid(key, "un texto", value);
        }
        return value.textValue();
    }

    private <T> Map<String, T> toMap(
            String key, JsonNode value, BiFunction<String, JsonNode, T> convert) {
        if (!value.isObject()) {
            throw invalid(key, "una sección", value);
        }
        Map<String, T> result = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> entry : value.properties()) {
            result.put(entry.getKey(), convert.apply(key + "." + entry.getKey(), entry.getValue()));
        }
        return Collections.unmodifiableMap(result);
    }

    private ConfigException invalid(String key, String expected, JsonNode value) {
        return new ConfigException(
                "[" + agent + "] " + key + " debe ser " + expected + ", pero es " + value);
    }
}
