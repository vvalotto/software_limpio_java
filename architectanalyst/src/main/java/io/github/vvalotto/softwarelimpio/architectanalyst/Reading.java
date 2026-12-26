package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.core.Severity;

import java.util.Locale;
import java.util.OptionalDouble;

/** Compara un valor medido con sus límites y arma el resultado. */
public final class Reading {

    private final String check;
    private final String metric;
    private final String module;
    private final OptionalDouble value;
    private OptionalDouble threshold = OptionalDouble.empty();
    private Direction direction = Direction.NEUTRAL;
    private Severity severity = Severity.INFO;

    private Reading(String check, String metric, String module, OptionalDouble value) {
        this.check = check;
        this.metric = metric;
        this.module = module;
        this.value = value;
    }

    /** Empieza con un valor, que se redondea a tres decimales. */
    public static Reading of(String check, String metric, String module, double value) {
        return new Reading(
                check, metric, module, OptionalDouble.of(Math.round(value * 1000) / 1000.0));
    }

    /** Algo que se tenía que medir y no se pudo. */
    public static Reading missing(String check, String metric, String module) {
        Reading reading = new Reading(check, metric, module, OptionalDouble.empty());
        reading.severity = Severity.WARNING;
        return reading;
    }

    /** Avisa si el valor supera el límite. */
    public Reading atMost(double limit) {
        return limited(limit, Direction.LOWER_IS_BETTER, value.orElseThrow() > limit);
    }

    /** Avisa si el valor no llega al límite. */
    public Reading atLeast(double limit) {
        return limited(limit, Direction.HIGHER_IS_BETTER, value.orElseThrow() < limit);
    }

    /** Vuelve crítico el resultado si el valor supera este límite. */
    public Reading criticalAbove(double limit) {
        if (value.orElseThrow() > limit) {
            severity = Severity.CRITICAL;
        }
        return this;
    }

    /** Solo informa: cada caso que suma ya tiene su propio resultado. */
    public Reading asTotal() {
        severity = Severity.INFO;
        return this;
    }

    private Reading limited(double limit, Direction better, boolean exceeded) {
        threshold = OptionalDouble.of(limit);
        direction = better;
        severity = exceeded ? Severity.WARNING : Severity.INFO;
        return this;
    }

    /** Termina el resultado con un mensaje, que admite los formatos de {@link String#format}. */
    public MetricResult say(String message, Object... values) {
        return new MetricResult(
                check,
                metric,
                module,
                value,
                threshold,
                direction,
                severity,
                String.format(Locale.ROOT, message, values),
                OptionalDouble.empty());
    }
}
