package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

/** No hay un reporte de cobertura que sirva. El mensaje está dirigido al usuario. */
final class UnusableReportException extends Exception {

    private static final long serialVersionUID = 1L;

    UnusableReportException(String message) {
        super(message);
    }

    UnusableReportException(String message, Throwable cause) {
        super(message, cause);
    }
}
