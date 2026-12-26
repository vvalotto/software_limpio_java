package com.ejemplo.clinica.arquitectura.comun;

/** Utilidades de texto que usa todo el sistema. */
public final class Texto {

    private Texto() {
    }

    /** Quita los espacios de los extremos. */
    public static String limpiar(String texto) {
        return texto.strip();
    }
}
