package com.ejemplo.clinica.arquitectura.arranque;

import com.ejemplo.clinica.arquitectura.aplicacion.AplicacionClinica;

/** Arma la aplicación. Nadie usa este paquete, y está bien que así sea. */
public final class Arranque {

    private Arranque() {
    }

    /** Crea la aplicación sin avisos a los pacientes. */
    public static AplicacionClinica crear() {
        return new AplicacionClinica(aviso -> { });
    }
}
