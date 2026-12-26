package com.ejemplo.clinica.diseno;

/** Arma etiquetas de envío. */
public class EtiquetaDeEnvio {

    /** Devuelve la ciudad de destino. */
    public String destino(Paciente paciente) {
        return paciente.direccion().ciudad().nombre();
    }
}
