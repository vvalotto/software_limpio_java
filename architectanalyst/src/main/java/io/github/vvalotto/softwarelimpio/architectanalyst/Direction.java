package io.github.vvalotto.softwarelimpio.architectanalyst;

/** Qué significa que una métrica suba. */
public enum Direction {
    /** Subir es empeorar. */
    LOWER_IS_BETTER,
    /** Subir es mejorar. */
    HIGHER_IS_BETTER,
    /** No tiene límite: un cambio no es bueno ni malo por sí solo. */
    NEUTRAL
}
