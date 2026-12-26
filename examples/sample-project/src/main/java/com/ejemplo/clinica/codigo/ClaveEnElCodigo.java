package com.ejemplo.clinica.codigo;

import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;

/** Prepara la clave con la que se cifran las historias clínicas. */
public class ClaveEnElCodigo {

    /** Devuelve la clave de cifrado. */
    public SecretKeySpec clave() {
        return new SecretKeySpec("clave-de-ejemplo".getBytes(StandardCharsets.UTF_8), "AES");
    }
}
