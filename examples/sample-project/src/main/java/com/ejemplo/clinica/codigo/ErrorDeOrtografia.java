package com.ejemplo.clinica.codigo;

/** Registra mensajes de laboratorio. */
public class ErrorDeOrtografia {

    // Messages are stored when we recieve them.
    private int recibidos;

    /** Registra un mensaje y devuelve el total. */
    public int registrar() {
        recibidos++;
        return recibidos;
    }
}
