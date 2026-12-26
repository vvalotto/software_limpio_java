package com.ejemplo.clinica.diseno;

/** Impresora que no imprime. */
public class ImpresoraDeshabilitada extends Impresora {

    @Override
    public String imprimir(String texto) {
        throw new UnsupportedOperationException("Sin impresora");
    }
}
