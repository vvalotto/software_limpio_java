package com.ejemplo.aplicacion;

import com.ejemplo.dominio.Cuenta;

import java.util.List;

/** Usa una cuenta. */
public class Banco {

    /** Abre una cuenta con un primer depósito. */
    public Cuenta abrir() {
        Cuenta cuenta = new Cuenta();
        cuenta.depositar(1);
        return cuenta;
    }
}
