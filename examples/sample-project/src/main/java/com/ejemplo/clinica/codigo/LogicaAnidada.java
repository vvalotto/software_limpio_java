package com.ejemplo.clinica.codigo;

/** Cuenta camas libres por sala. */
public class LogicaAnidada {

    /** Cuenta las camas libres de las salas habilitadas. */
    public int contarLibres(int[][] salas, boolean urgencia) {
        int libres = 0;
        for (int[] sala : salas) {
            if (sala.length > 0) {
                for (int cama : sala) {
                    if (cama == 0) {
                        if (urgencia) {
                            libres++;
                        } else if (sala.length > 2) {
                            libres++;
                        }
                    }
                }
            }
        }
        return libres;
    }
}
