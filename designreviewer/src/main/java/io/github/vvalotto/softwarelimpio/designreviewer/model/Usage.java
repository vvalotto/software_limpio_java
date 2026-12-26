package io.github.vvalotto.softwarelimpio.designreviewer.model;

import java.util.List;
import java.util.Set;

/**
 * Lo que usa un método.
 *
 * @param fields atributos de instancia propios
 * @param calls métodos de su mismo objeto, como {@code nombre/cantidad de argumentos}
 * @param ownAccesses veces que usa un atributo o un método propio
 * @param chains accesos encadenados a otros objetos
 */
public record Usage(
        Set<String> fields, Set<String> calls, int ownAccesses, List<AccessChain> chains) {

    public Usage {
        fields = Set.copyOf(fields);
        calls = Set.copyOf(calls);
        chains = List.copyOf(chains);
    }
}
