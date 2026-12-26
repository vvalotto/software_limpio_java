package io.github.vvalotto.softwarelimpio.core;

/** La configuración no se puede usar. El mensaje está dirigido al usuario. */
public class ConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
