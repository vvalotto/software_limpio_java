package com.ejemplo.clinica.diseno;

/** Conoce a casi todas las clases del paquete. */
public class CentroDeControl {

    private final Impresora impresora;
    private final BuscadorDePacientes buscador;
    private final AgendaDeSalas agenda;
    private final CalculadoraDeDosis dosis;
    private final CalculadoraDeAranceles aranceles;

    /** Recibe todos sus colaboradores. */
    public CentroDeControl(
            Impresora impresora, BuscadorDePacientes buscador, AgendaDeSalas agenda,
            CalculadoraDeDosis dosis, CalculadoraDeAranceles aranceles) {
        this.impresora = impresora;
        this.buscador = buscador;
        this.agenda = agenda;
        this.dosis = dosis;
        this.aranceles = aranceles;
    }

    /** Resume el estado de la clínica. */
    public String resumir(Paciente paciente) {
        return impresora.imprimir(buscador.buscar("a", "b", "c")
                + agenda.liberar(1, 0L, false)
                + dosis.calcular(paciente)
                + aranceles.consulta(30, true)
                + new InformeExtenso().armar(1, 0));
    }
}
