package io.github.vvalotto.softwarelimpio.designreviewer.model;

/** Qué hace el cuerpo de un método. */
public enum Body {
    /** No tiene cuerpo: es abstracto o nativo. */
    NONE,
    /** Está vacío. */
    EMPTY,
    /** Solo lanza una excepción que dice que la operación no se admite. */
    REFUSES,
    /** Hace algo. */
    REAL
}
