package com.ejemplo.clinica.codigo;

/** Clasifica pacientes por edad. */
public class ClasificadorDeEdad {

    /** Devuelve el grupo etario. */
    public String clasificar(int edad) {
        if (edad > 90) {
            return "nonagenario";
        }
        if (edad > 80) {
            return "octogenario";
        }
        if (edad > 70) {
            return "septuagenario";
        }
        if (edad > 60) {
            return "sexagenario";
        }
        if (edad > 50) {
            return "mayor de 50";
        }
        if (edad > 40) {
            return "mayor de 40";
        }
        if (edad > 30) {
            return "mayor de 30";
        }
        if (edad > 20) {
            return "joven";
        }
        if (edad > 12) {
            return "adolescente";
        }
        if (edad > 2) {
            return "infante";
        }
        if (edad > 0) {
            return "lactante";
        }
        return "neonato";
    }
}
