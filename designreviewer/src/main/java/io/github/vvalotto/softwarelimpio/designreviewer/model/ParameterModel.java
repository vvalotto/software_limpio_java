package io.github.vvalotto.softwarelimpio.designreviewer.model;

/**
 * Un parámetro.
 *
 * @param name nombre
 * @param type nombre simple del tipo
 * @param typeName nombre completo del tipo; solo el simple si no se importa
 * @param declaredType el tipo como está escrito, sin espacios
 * @param isVarargs si recibe una cantidad variable de valores
 * @param uses veces que el método usa un dato o un método suyo
 */
public record ParameterModel(
        String name,
        String type,
        String typeName,
        String declaredType,
        boolean isVarargs,
        int uses) {}
