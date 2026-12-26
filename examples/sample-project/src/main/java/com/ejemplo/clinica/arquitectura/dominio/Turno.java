package com.ejemplo.clinica.arquitectura.dominio;

import com.ejemplo.clinica.arquitectura.infraestructura.BaseDeDatos;

/** Turno que se guarda a sí mismo. */
public class Turno {

    /** Guarda el turno. */
    public String guardar(BaseDeDatos base) {
        return base.guardar("turno");
    }
}
