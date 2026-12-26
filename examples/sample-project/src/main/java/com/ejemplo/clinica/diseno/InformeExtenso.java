package com.ejemplo.clinica.diseno;

/** Arma el informe diario. */
public class InformeExtenso {

    /** Devuelve el informe completo. */
    public String armar(int turnos, int ausentes) {
        StringBuilder informe = new StringBuilder();
        informe.append("Clínica\n");
        informe.append("Informe diario\n");
        informe.append("\n");
        informe.append("Turnos\n");
        informe.append("------\n");
        informe.append("Otorgados: ").append(turnos).append('\n');
        informe.append("Ausentes: ").append(ausentes).append('\n');
        informe.append("Atendidos: ").append(turnos - ausentes).append('\n');
        informe.append("\n");
        informe.append("Observaciones\n");
        informe.append("-------------\n");
        informe.append("Sin novedades\n");
        informe.append("\n");
        informe.append("Personal\n");
        informe.append("--------\n");
        informe.append("Completo\n");
        informe.append("\n");
        informe.append("Insumos\n");
        informe.append("-------\n");
        informe.append("Suficientes\n");
        informe.append("Fin del informe\n");
        return informe.toString();
    }
}
