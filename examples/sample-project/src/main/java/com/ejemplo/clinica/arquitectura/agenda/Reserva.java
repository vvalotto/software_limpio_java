package com.ejemplo.clinica.arquitectura.agenda;

import com.ejemplo.clinica.arquitectura.comun.Texto;
import com.ejemplo.clinica.arquitectura.facturacion.Factura;

/** Reserva de un turno. */
public class Reserva {

    /** Factura la reserva. */
    public Factura facturar() {
        return new Factura(this);
    }

    /** Devuelve el código de la reserva. */
    public String codigo() {
        return Texto.limpiar(" R1 ");
    }
}
