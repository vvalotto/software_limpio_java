package io.github.vvalotto.softwarelimpio.architectanalyst.history;

/**
 * Un valor medido.
 *
 * @param metric nombre de la métrica
 * @param module paquete, clase o proyecto medido
 * @param value valor
 */
public record Measure(String metric, String module, double value) {}
