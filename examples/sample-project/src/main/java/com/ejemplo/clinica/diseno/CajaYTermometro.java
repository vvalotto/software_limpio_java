package com.ejemplo.clinica.diseno;

/** Mezcla dos responsabilidades sin relación. */
public class CajaYTermometro {

    private int saldo;
    private int temperatura;

    /** Suma dinero a la caja. */
    public void cobrar(int importe) {
        saldo += importe;
    }

    /** Resta dinero de la caja y devuelve lo que queda. */
    public int pagar(int importe) {
        saldo -= importe;
        return saldo;
    }

    /** Sube la temperatura. */
    public void calentar(int grados) {
        temperatura += grados;
    }

    /** Indica si hay fiebre. */
    public boolean hayFiebre() {
        return temperatura > 37;
    }
}
