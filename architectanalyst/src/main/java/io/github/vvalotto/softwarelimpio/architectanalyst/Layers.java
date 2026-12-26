package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.ConfigException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Capas del proyecto. Un paquete pertenece a la primera capa que aparece en su nombre.
 *
 * @param allowed capas de las que puede depender cada una
 */
public record Layers(Map<String, List<String>> allowed) {

    public Layers {
        allowed = Map.copyOf(allowed);
        for (Map.Entry<String, List<String>> layer : allowed.entrySet()) {
            for (String dependency : layer.getValue()) {
                if (!allowed.containsKey(dependency)) {
                    throw new ConfigException(
                            "[architectanalyst.layers] '%s' depende de '%s', que no está declarada"
                                    .formatted(layer.getKey(), dependency));
                }
            }
        }
    }

    /** Indica si se declaró alguna capa. */
    public boolean isEmpty() {
        return allowed.isEmpty();
    }

    /** Capa de un paquete. */
    public Optional<String> of(String packageName) {
        return Arrays.stream(packageName.split("\\.")).filter(allowed::containsKey).findFirst();
    }

    /** Indica si una capa puede usar otra. */
    public boolean allows(String from, String to) {
        return from.equals(to) || allowed.get(from).contains(to);
    }
}
