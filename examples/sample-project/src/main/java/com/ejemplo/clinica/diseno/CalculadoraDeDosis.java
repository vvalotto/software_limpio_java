package com.ejemplo.clinica.diseno;

/** Calcula dosis de medicación. */
public class CalculadoraDeDosis {

    private final int factor = 2;

    /** Devuelve la dosis para el paciente. */
    public int calcular(Paciente paciente) {
        int base = paciente.peso() * factor;
        if (paciente.edad() > 65) {
            base -= paciente.edad() / 10;
        }
        return base + paciente.altura() / 100;
    }
}
