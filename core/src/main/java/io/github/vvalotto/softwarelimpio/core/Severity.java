package io.github.vvalotto.softwarelimpio.core;

/** Gravedad de un hallazgo, de menor a mayor. */
public enum Severity {
    INFO,
    WARNING,
    ERROR,
    CRITICAL;

    /** Nombre usado en los reportes. */
    public String label() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
