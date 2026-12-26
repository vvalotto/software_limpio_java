package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.designreviewer.model.ProjectModel;

import java.util.List;

/**
 * Una verificación de diseño.
 *
 * <p>Las implementaciones se registran con {@link java.util.ServiceLoader}.
 */
public interface DesignAnalyzer {

    /** Identificador usado en la configuración y en los reportes. */
    String id();

    /** Analiza el proyecto y devuelve los problemas que encuentra. */
    List<Finding> analyze(ProjectModel project, DesignReviewerConfig config);
}
