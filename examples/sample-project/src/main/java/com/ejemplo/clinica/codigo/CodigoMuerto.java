package com.ejemplo.clinica.codigo;

import java.util.List;

/** Da formato al nombre de un paciente. */
public class CodigoMuerto {

    /** Devuelve el nombre en mayúsculas. */
    public String formatear(String nombre) {
        return nombre.toUpperCase();
    }

    private String abreviar(String nombre) {
        return nombre.substring(0, 1);
    }
}
