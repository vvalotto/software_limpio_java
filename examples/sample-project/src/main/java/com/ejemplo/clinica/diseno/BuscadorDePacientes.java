package com.ejemplo.clinica.diseno;

/** Busca pacientes. */
public class BuscadorDePacientes {

    /** Devuelve el criterio de búsqueda. */
    public String buscar(String nombre, String documento, String telefono) {
        return nombre + documento + telefono;
    }
}
