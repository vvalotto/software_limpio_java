package io.github.vvalotto.softwarelimpio.codeguard;

import io.github.vvalotto.softwarelimpio.core.AnalysisFailure;
import io.github.vvalotto.softwarelimpio.core.Finding;

import java.util.List;

/**
 * Lo que devuelve una herramienta.
 *
 * @param findings problemas encontrados
 * @param failures archivos que no pudo analizar
 */
public record EngineResult(List<Finding> findings, List<AnalysisFailure> failures) {

    public EngineResult {
        findings = List.copyOf(findings);
        failures = List.copyOf(failures);
    }
}
