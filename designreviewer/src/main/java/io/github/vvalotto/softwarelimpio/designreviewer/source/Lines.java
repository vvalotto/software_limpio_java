package io.github.vvalotto.softwarelimpio.designreviewer.source;

import net.sourceforge.pmd.lang.java.ast.JavaNode;

/** Cuenta líneas. */
final class Lines {

    private Lines() {}

    /**
     * Líneas desde el nombre de la declaración hasta su cierre, sin anotaciones ni Javadoc.
     *
     * <p>{@code getEndLine()} de PMD no sirve: en una declaración devuelve la línea del nombre.
     */
    static int of(JavaNode declaration) {
        int end =
                declaration.getTextDocument().toLocation(declaration.getTextRegion()).getEndLine();
        return end - declaration.getReportLocation().getStartLine() + 1;
    }
}
