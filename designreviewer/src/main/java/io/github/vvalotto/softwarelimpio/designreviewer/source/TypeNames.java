package io.github.vvalotto.softwarelimpio.designreviewer.source;

import net.sourceforge.pmd.lang.java.ast.ASTType;
import net.sourceforge.pmd.lang.java.symbols.JClassSymbol;
import net.sourceforge.pmd.lang.java.types.JTypeMirror;

import java.util.Optional;

/** Nombres de tipos. De los que no se importan solo se conoce el nombre simple. */
final class TypeNames {

    private TypeNames() {}

    static Optional<String> of(ASTType type) {
        return of(type.getTypeMirror());
    }

    static Optional<String> of(JTypeMirror type) {
        return type.getSymbol() instanceof JClassSymbol symbol
                ? Optional.of(symbol.getBinaryName())
                : Optional.empty();
    }

    static String ofOrText(ASTType type) {
        return of(type).orElseGet(() -> text(type));
    }

    static String text(ASTType type) {
        return type.getText().toString().replaceAll("\\s", "");
    }
}
