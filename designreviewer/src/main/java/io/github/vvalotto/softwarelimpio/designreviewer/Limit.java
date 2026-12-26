package io.github.vvalotto.softwarelimpio.designreviewer;

import java.util.Locale;

/**
 * Límites configurables, calibrados para Java: ver la decisión 0009.
 *
 * <p>Los {@code MAX_} avisan cuando el valor supera el límite; los {@code MIN_}, cuando lo alcanza.
 */
public enum Limit {
    /** Clases del proyecto de las que puede depender otra. */
    MAX_CBO(10),
    /** Grupos de métodos sin relación que puede tener una clase. */
    MAX_LCOM(1),
    /** Suma de la complejidad de los métodos de una clase. */
    MAX_WMC(50),
    /** Ancestros del proyecto que puede tener una clase. */
    MAX_DIT(5),
    /** Paquetes de los que puede importar un archivo. */
    MAX_FAN_OUT(10),
    /** Métodos públicos de una clase. */
    MAX_GOD_OBJECT_METHODS(20),
    /** Líneas de una clase. */
    MAX_GOD_OBJECT_LINES(500),
    /** Líneas de un método. */
    MAX_METHOD_LINES(30),
    /** Parámetros de un método. */
    MAX_PARAMETERS(5),
    /** Accesos encadenados a objetos del proyecto. */
    MAX_DEMETER_DEPTH(1),
    /** Parámetros que forman un grupo repetido. */
    MIN_DATA_CLUMP_SIZE(3),
    /** Métodos en los que tiene que aparecer el grupo. */
    MIN_DATA_CLUMP_OCCURRENCES(2),
    /** Parámetros del mismo tipo básico. */
    MIN_PRIMITIVE_PARAMS(3),
    /** Usos de un mismo parámetro para considerar que el método pertenece a otra clase. */
    MIN_FEATURE_ENVY_ACCESSES(3),
    /** Métodos abstractos que puede declarar una interfaz. */
    MAX_ABSTRACT_METHODS(5),
    /** Colaboradores que una clase puede crear al construirse. */
    MAX_CONCRETE_DEPENDENCIES(2);

    private final int defaultValue;

    Limit(int defaultValue) {
        this.defaultValue = defaultValue;
    }

    /** Valor si no se configura otro. */
    public int defaultValue() {
        return defaultValue;
    }

    /** Clave en el archivo de configuración. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
