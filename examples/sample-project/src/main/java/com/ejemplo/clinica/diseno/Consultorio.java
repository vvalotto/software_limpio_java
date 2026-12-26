package com.ejemplo.clinica.diseno;

/** Consultorio con su médico. */
public class Consultorio {

    private Medico medico;

    /** Ocupa el consultorio. */
    public void ocupar(Medico nuevo) {
        this.medico = nuevo;
        nuevo.asignar(this);
    }

    /** Indica si está ocupado. */
    public boolean ocupado() {
        return medico != null;
    }
}
