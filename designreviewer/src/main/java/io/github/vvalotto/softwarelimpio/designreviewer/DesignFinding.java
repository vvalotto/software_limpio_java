package io.github.vvalotto.softwarelimpio.designreviewer;

import io.github.vvalotto.softwarelimpio.core.Finding;
import io.github.vvalotto.softwarelimpio.core.Severity;
import io.github.vvalotto.softwarelimpio.designreviewer.model.MethodModel;
import io.github.vvalotto.softwarelimpio.designreviewer.model.TypeModel;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Arma un hallazgo con los datos que DesignReviewer agrega al reporte. */
public final class DesignFinding {

    private final String check;
    private final Path file;
    private final Map<String, Object> details = new HashMap<>();
    private int line;
    private Severity severity = Severity.WARNING;

    private DesignFinding(String check, TypeModel type) {
        this.check = check;
        this.file = type.file();
        this.line = type.line();
        details.put(DesignDetails.CLASS, type.simpleName());
    }

    /** Empieza un hallazgo sobre un tipo. */
    public static DesignFinding of(String check, TypeModel type) {
        return new DesignFinding(check, type);
    }

    /** Lo ubica en un método en lugar de en el tipo. */
    public DesignFinding at(MethodModel method) {
        return at(method.line());
    }

    /** Lo ubica en una línea. */
    public DesignFinding at(int otherLine) {
        line = otherLine;
        return this;
    }

    /** Lo marca como crítico si se cumple la condición. */
    public DesignFinding criticalIf(boolean condition) {
        severity = condition ? Severity.CRITICAL : Severity.WARNING;
        return this;
    }

    /** Registra el valor medido y su límite. */
    public DesignFinding measured(int value, int threshold) {
        details.put(DesignDetails.CURRENT_VALUE, value);
        details.put(DesignDetails.THRESHOLD, threshold);
        return this;
    }

    /** Registra el principio que se incumple y el nombre del problema. */
    public DesignFinding breaks(SolidPrinciple principle, String smell) {
        details.put(DesignDetails.PRINCIPLE, principle.name());
        return smell(smell);
    }

    /** Registra el nombre del problema, si no incumple un principio en particular. */
    public DesignFinding smell(String smell) {
        details.put(DesignDetails.SMELL, smell);
        return this;
    }

    /** Registra qué conviene hacer y cuántas horas puede llevar. */
    public DesignFinding suggest(String suggestion, double effortHours) {
        details.put(DesignDetails.SUGGESTION, suggestion);
        details.put(DesignDetails.EFFORT, effortHours);
        return this;
    }

    /** Termina el hallazgo. */
    public Finding say(String message) {
        return new Finding(check, severity, message, file, line, details);
    }
}
