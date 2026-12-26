package io.github.vvalotto.softwarelimpio.codeguard;

/**
 * Datos de una verificación.
 *
 * @param id identificador usado en la configuración y en los reportes
 * @param priority de 1 (más alta) a 10; pre-commit ejecuta de 1 a 3
 * @param enabledByDefault si se ejecuta sin que la configuración la pida
 */
public record CheckInfo(String id, int priority, boolean enabledByDefault) {

    /** Crea una verificación que se ejecuta por defecto. */
    public CheckInfo(String id, int priority) {
        this(id, priority, true);
    }
}
