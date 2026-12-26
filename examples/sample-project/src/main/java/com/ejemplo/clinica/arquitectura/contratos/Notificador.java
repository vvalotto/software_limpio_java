package com.ejemplo.clinica.arquitectura.contratos;

/** Envía avisos a los pacientes. */
public interface Notificador {

    /** Envía un aviso. */
    void enviar(String aviso);
}
