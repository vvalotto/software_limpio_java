package com.ejemplo.clinica.diseno;

/** Médico con su consultorio. */
public class Medico {

    private Consultorio consultorio;

    /** Asigna el consultorio. */
    public void asignar(Consultorio nuevo) {
        this.consultorio = nuevo;
    }

    /** Indica si tiene consultorio. */
    public boolean atiende() {
        return consultorio != null;
    }
}
