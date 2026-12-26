package io.github.vvalotto.softwarelimpio.architectanalyst;

import java.util.Locale;

/**
 * Límites configurables, calibrados para Java: ver la decisión 0013.
 *
 * <p>Los {@code MAX_} avisan cuando el valor los supera; los {@code MIN_}, cuando no llega.
 */
public enum Threshold {
    /** Inestabilidad de un paquete. */
    MAX_INSTABILITY(0.8, 1),
    /** Distancia a la secuencia principal que se avisa. */
    MAX_DISTANCE_WARNING(0.5, 1),
    /** Distancia a la secuencia principal que es crítica. */
    MAX_DISTANCE_CRITICAL(0.7, 1),
    /** Cohesión relacional de un paquete. */
    MIN_RELATIONAL_COHESION(1, 1000),
    /** Tipos de un paquete. */
    MAX_PACKAGE_CLASSES(30, 100_000),
    /** Paquetes que pueden depender de otro. */
    MAX_PACKAGE_CA(10, 100_000),
    /** Porcentaje de líneas cubiertas por las pruebas. */
    MIN_COVERAGE(80, 100);

    private final double defaultValue;
    private final double highest;

    Threshold(double defaultValue, double highest) {
        this.defaultValue = defaultValue;
        this.highest = highest;
    }

    /** Valor si no se configura otro. */
    public double defaultValue() {
        return defaultValue;
    }

    /** Mayor valor que se puede configurar. */
    public double highest() {
        return highest;
    }

    /** Clave en el archivo de configuración. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
