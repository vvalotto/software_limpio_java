package com.ejemplo.clinica.arquitectura.infraestructura;

import com.ejemplo.clinica.arquitectura.comun.Texto;

/** Acceso a la base de datos. */
public class BaseDeDatos {

    /** Guarda un registro. */
    public String guardar(String registro) {
        return Texto.limpiar(registro);
    }
}
