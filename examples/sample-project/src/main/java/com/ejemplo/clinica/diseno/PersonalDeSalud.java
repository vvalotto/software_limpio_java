package com.ejemplo.clinica.diseno;

/** Todo lo que puede hacer el personal de salud. */
public interface PersonalDeSalud {

    /** Tarea: diagnosticar. */
    void diagnosticar();

    /** Tarea: operar. */
    void operar();

    /** Tarea: recetar. */
    void recetar();

    /** Tarea: vacunar. */
    void vacunar();

    /** Tarea: facturar. */
    void facturar();

    /** Tarea: limpiar. */
    void limpiar();
}
