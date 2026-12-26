package com.ejemplo.clinica.codigo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClasificadorDeEdadTest {

    @Test
    void clasificaAUnJoven() {
        assertEquals("joven", new ClasificadorDeEdad().clasificar(25));
    }
}
