package io.github.vvalotto.softwarelimpio.architectanalyst;

import io.github.vvalotto.softwarelimpio.architectanalyst.model.ProjectModel;

import java.util.List;

/**
 * Una métrica de arquitectura.
 *
 * <p>Las implementaciones se registran con {@link java.util.ServiceLoader}.
 */
public interface ArchitectureMetric {

    /** Identificador usado en la configuración y en los reportes. */
    String id();

    /** Mide el proyecto. Devuelve todos los valores, no solo los que superan un límite. */
    List<MetricResult> measure(ProjectModel project, ArchitectAnalystConfig config);
}
