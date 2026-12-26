package com.ejemplo.clinica.arquitectura.facturacion;

import com.ejemplo.clinica.arquitectura.agenda.Reserva;
import com.ejemplo.clinica.arquitectura.comun.Texto;

/** Factura de una reserva. */
public class Factura {

    private final Reserva reserva;

    /** Crea la factura de una reserva. */
    public Factura(Reserva reserva) {
        this.reserva = reserva;
    }

    /** Devuelve el detalle. */
    public String detalle() {
        return Texto.limpiar(reserva.codigo());
    }
}
