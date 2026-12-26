package com.ejemplo.clinica.codigo;

/** Interpreta números escritos por el usuario. */
public class ErrorSilenciado {

    /** Devuelve el número, o cero si no se puede leer. */
    public int leer(String texto) {
        int valor = 0;
        try {
            valor = Integer.parseInt(texto);
        } catch (NumberFormatException e) {
        }
        return valor;
    }
}
