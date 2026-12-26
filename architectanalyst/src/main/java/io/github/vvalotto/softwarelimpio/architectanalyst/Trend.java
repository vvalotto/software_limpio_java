package io.github.vvalotto.softwarelimpio.architectanalyst;

import java.util.Locale;

/** Cambio de una métrica respecto de la corrida con la que se compara. */
public enum Trend {
    IMPROVING,
    STABLE,
    DEGRADING,
    /** Cambió, pero la métrica no tiene un sentido mejor que otro. */
    CHANGED;

    private static final double SAME = 1e-9;

    static Trend between(double before, double now, Direction direction) {
        if (Math.abs(now - before) < SAME) {
            return STABLE;
        }
        return switch (direction) {
            case LOWER_IS_BETTER -> now < before ? IMPROVING : DEGRADING;
            case HIGHER_IS_BETTER -> now > before ? IMPROVING : DEGRADING;
            case NEUTRAL -> CHANGED;
        };
    }

    /** Nombre usado en los reportes. */
    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
