package com.ejemplo.clinica.diseno;

/** Otorga turnos. */
public class ServicioDeTurnos {

    private final Impresora impresora;
    private final BuscadorDePacientes buscador;
    private final AgendaDeSalas agenda;

    /** Crea el servicio con sus colaboradores. */
    public ServicioDeTurnos() {
        this.impresora = new Impresora();
        this.buscador = new BuscadorDePacientes();
        this.agenda = new AgendaDeSalas();
    }

    /** Otorga un turno. */
    public String otorgar(int sala) {
        String paciente = buscador.buscar("Ana", "1", "2");
        return impresora.imprimir(paciente + agenda.reservar(sala, 0L, false));
    }
}
