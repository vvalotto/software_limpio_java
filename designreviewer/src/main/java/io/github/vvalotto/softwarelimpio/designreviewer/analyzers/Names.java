package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import java.util.Collection;
import java.util.stream.Collectors;

/** Nombres de tipos para los mensajes. */
final class Names {

    private Names() {}

    static String list(Collection<String> names) {
        return names.stream().map(Names::simple).sorted().collect(Collectors.joining(", "));
    }

    static String simple(String name) {
        return name.substring(name.lastIndexOf('.') + 1).replace('$', '.');
    }
}
