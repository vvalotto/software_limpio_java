package com.ejemplo.clinica.codigo;

public class SinDocumentar {

    public int duracionEnMinutos(int turnos) {
        return turnos * 15;
    }

    public int turnosPorHora() {
        return 60 / 15;
    }
}
