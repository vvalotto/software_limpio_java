package io.github.vvalotto.softwarelimpio.designreviewer.analyzers;

import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.util.Collection;
import java.util.stream.Collectors;

/** Nombres para los mensajes. */
final class Names {

    private Names() {}

    static String list(Collection<String> names) {
        return names.stream().map(Names::simple).sorted().collect(Collectors.joining(", "));
    }

    static String of(TypeModel type, MethodModel method) {
        return type.simpleName() + "." + method.name();
    }

    static String simple(String name) {
        return name.substring(name.lastIndexOf('.') + 1).replace('$', '.');
    }
}
