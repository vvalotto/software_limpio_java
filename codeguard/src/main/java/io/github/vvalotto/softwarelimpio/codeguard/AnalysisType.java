package io.github.vvalotto.softwarelimpio.codeguard;

/** Momento en que se ejecuta CodeGuard. */
public enum AnalysisType {
    /** Solo verificaciones prioritarias, con límite de tiempo. */
    PRE_COMMIT,
    /** Todas las verificaciones habilitadas. */
    PR_REVIEW,
    /** Todas las verificaciones habilitadas. */
    FULL
}
