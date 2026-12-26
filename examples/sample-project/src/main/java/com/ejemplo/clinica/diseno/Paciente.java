package com.ejemplo.clinica.diseno;

/** Paciente de la clínica. */
public record Paciente(String nombre, int edad, int peso, int altura, Direccion direccion) {

    /** Domicilio del paciente. */
    public record Direccion(Ciudad ciudad) {
    }

    /** Ciudad del domicilio. */
    public record Ciudad(String nombre) {
    }
}
