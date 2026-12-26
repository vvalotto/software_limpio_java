package com.ejemplo.dominio;

/** Cuenta con un método que recibe demasiados parámetros. */
public class Cuenta {

    private int saldo;

    /** Suma un monto. */
    public void depositar(int monto) {
        saldo += monto;
    }

    /** Suma varios montos. */
    public int depositar(int a, int b, int c, int d, int e, int f) {
        saldo += a + b + c + d + e + f;
        return saldo;
    }
}
