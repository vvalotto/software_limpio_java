package com.ejemplo.clinica.diseno;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

/** Exporta importes a un archivo. */
public class ExportadorUniversal {

    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

    /** Escribe el importe y devuelve la dirección del archivo. */
    public URI exportar(Path destino, BigDecimal importe, LocalDate fecha) throws IOException {
        String texto = NumberFormat.getInstance(Locale.ROOT).format(importe) + " " + fecha;
        Files.writeString(destino, ESPACIOS.matcher(texto).replaceAll(";"), StandardCharsets.UTF_8);
        return destino.toUri();
    }
}
