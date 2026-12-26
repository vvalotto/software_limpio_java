package com.ejemplo.clinica.diseno;

/** Reserva y libera salas. */
public class AgendaDeSalas {

    /** Reserva una sala. */
    public String reservar(int sala, long inicio, boolean urgente) {
        return "reserva " + sala + inicio + urgente;
    }

    /** Libera una sala. */
    public String liberar(int sala, long inicio, boolean urgente) {
        return "libre " + sala + inicio + urgente;
    }
}
