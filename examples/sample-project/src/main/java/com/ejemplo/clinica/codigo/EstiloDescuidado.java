package com.ejemplo.clinica.codigo;

/** Suma importes de una factura. */
public class EstiloDescuidado {

    /** Devuelve el total sin importes negativos. */
    public int Calcular_Total(int[] importes) {
        int Total=0;
		for(int importe:importes)
            if(importe>0) Total+=importe;
        return Total;
    }
}
