package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.util.List;

/**
 * Accesos encadenados que parten de una variable, como {@code a.b().c()}.
 *
 * @param rootType tipo de la variable
 * @param steps accesos en orden: {@code nombre} si es un atributo, {@code nombre/cantidad de
 *     argumentos} si es una llamada
 * @param text la cadena sin argumentos, para los mensajes
 * @param line línea
 */
public record AccessChain(String rootType, List<String> steps, String text, int line) {

    public AccessChain {
        steps = List.copyOf(steps);
    }
}
