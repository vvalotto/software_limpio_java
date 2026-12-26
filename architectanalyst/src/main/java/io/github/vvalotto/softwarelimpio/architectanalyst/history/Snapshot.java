package io.github.vvalotto.softwarelimpio.architectanalyst.history;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Lo que se midió en una corrida.
 *
 * @param timestamp fecha y hora, en formato ISO 8601
 * @param sprint identificador del sprint, o nulo si no se indicó
 * @param targets rutas analizadas
 * @param measures valores medidos
 */
public record Snapshot(
        String timestamp,
        @JsonProperty("sprint_id") String sprint,
        List<String> targets,
        List<Measure> measures) {

    public Snapshot {
        targets = List.copyOf(targets);
        measures = List.copyOf(measures);
    }

    /** Valor de una métrica en un módulo, si se midió. */
    public OptionalDouble value(String metric, String module) {
        return measures.stream()
                .filter(measure ->
                        measure.metric().equals(metric) && measure.module().equals(module))
                .mapToDouble(Measure::value)
                .findFirst();
    }

    /** Nombre para mostrar: el sprint, si se indicó, y la fecha. */
    public String title() {
        String date = timestamp.substring(0, 10);
        return sprint == null ? "la corrida del " + date : sprint + " (" + date + ")";
    }
}
