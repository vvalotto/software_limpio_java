package io.github.vvalotto.softwarelimpio.codeguard;

/**
 * Datos de una verificación.
 *
 * @param id identificador usado en la configuración y en los reportes
 * @param priority de 1 (más alta) a 10; pre-commit ejecuta de 1 a 3
 */
public record CheckInfo(String id, int priority) {}
