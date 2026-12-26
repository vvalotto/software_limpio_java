package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.ConfigException;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Paquetes terminales: se espera que nadie dependa de ellos. */
public final class LayerRoles {

    private static final String LEAF = "leaf";
    private static final List<String> VALID = List.of(LEAF, "stable");

    private final Map<String, String> roles;

    /**
     * Crea los roles a partir de la configuración.
     *
     * @param roles rol de los paquetes que coinciden con cada patrón, en orden de prioridad
     */
    public LayerRoles(Map<String, String> roles) {
        this.roles = roles;
        roles.forEach((pattern, role) -> {
            if (!VALID.contains(role)) {
                throw new ConfigException(
                        "[architectanalyst.layer_roles] '%s' debe ser leaf o stable, pero es '%s'"
                                .formatted(pattern, role));
            }
        });
    }

    /** Indica si un paquete es terminal. */
    public boolean isLeaf(String packageName) {
        Path path = Path.of(packageName.replace('.', '/'));
        return roles.entrySet().stream()
                .filter(role -> matches(path, role.getKey()))
                .findFirst()
                .filter(role -> role.getValue().equals(LEAF))
                .isPresent();
    }

    private static boolean matches(Path path, String pattern) {
        return FileSystems.getDefault()
                .getPathMatcher("glob:{" + pattern + ",**/" + pattern + "}")
                .matches(path);
    }
}
