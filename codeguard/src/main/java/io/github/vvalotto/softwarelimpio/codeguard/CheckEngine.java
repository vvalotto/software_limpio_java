package io.github.vvalotto.softwarelimpio.codeguard;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Herramienta que ejecuta una o más verificaciones.
 *
 * <p>Recibe todos los archivos juntos, para que la herramienta arranque y lea el código una sola
 * vez. Las implementaciones se registran con {@link java.util.ServiceLoader}.
 */
public interface CheckEngine {

    /** Nombre de la herramienta, para informar fallas. */
    String name();

    /** Verificaciones que sabe ejecutar. */
    List<CheckInfo> checks();

    /** Ejecuta las verificaciones pedidas, que son siempre un subconjunto de {@link #checks()}. */
    EngineResult analyze(List<Path> files, Set<String> checks, CodeGuardConfig config);
}
