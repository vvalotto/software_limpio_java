package com.ejemplo.clinica.arquitectura.aplicacion;

import com.ejemplo.clinica.arquitectura.agenda.Reserva;
import com.ejemplo.clinica.arquitectura.comun.Texto;
import com.ejemplo.clinica.arquitectura.contratos.Notificador;

/** Punto de entrada de la aplicación. */
public class AplicacionClinica {

    private final Notificador notificador;

    /** Crea la aplicación. */
    public AplicacionClinica(Notificador notificador) {
        this.notificador = notificador;
    }

    /** Confirma una reserva. */
    public void confirmar(Reserva reserva) {
        notificador.enviar(Texto.limpiar(reserva.facturar().detalle()));
    }
}
