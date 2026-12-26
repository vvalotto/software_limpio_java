package com.ejemplo.clinica.diseno;

import java.time.LocalDate;

/** Da de alta pacientes. */
public class AltaDePaciente {

    /** Devuelve la ficha del paciente. */
    public String registrar(
            long documento, String nombre, LocalDate nacimiento,
            boolean socio, int plan, char grupo) {
        return documento + nombre + nacimiento + socio + plan + grupo;
    }
}
