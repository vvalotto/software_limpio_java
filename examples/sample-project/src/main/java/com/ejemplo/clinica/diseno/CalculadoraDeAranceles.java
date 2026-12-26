package com.ejemplo.clinica.diseno;

/** Calcula aranceles por práctica. */
public class CalculadoraDeAranceles {

    /** Arancel de consulta. */
    public int consulta(int edad, boolean socio) {
        if (edad < 3) {
            return 0;
        }
        if (edad > 65 && socio) {
            return 100 / 2;
        }
        return socio ? 100 - 10 : 100;
    }

    /** Arancel de radiografia. */
    public int radiografia(int edad, boolean socio) {
        if (edad < 3) {
            return 0;
        }
        if (edad > 65 && socio) {
            return 200 / 2;
        }
        return socio ? 200 - 10 : 200;
    }

    /** Arancel de ecografia. */
    public int ecografia(int edad, boolean socio) {
        if (edad < 3) {
            return 0;
        }
        if (edad > 65 && socio) {
            return 300 / 2;
        }
        return socio ? 300 - 10 : 300;
    }

    /** Arancel de tomografia. */
    public int tomografia(int edad, boolean socio) {
        if (edad < 3) {
            return 0;
        }
        if (edad > 65 && socio) {
            return 400 / 2;
        }
        return socio ? 400 - 10 : 400;
    }

    /** Arancel de resonancia. */
    public int resonancia(int edad, boolean socio) {
        if (edad < 3) {
            return 0;
        }
        if (edad > 65 && socio) {
            return 500 / 2;
        }
        return socio ? 500 - 10 : 500;
    }
}
