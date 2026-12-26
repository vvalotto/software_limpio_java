package io.github.vvalotto.softwarelimpio.acceptance;

/** Un defecto plantado en el proyecto de ejemplo y la verificación que debe encontrarlo. */
record ExpectedDefect(String agent, String check, String file, String symbol, String reason) {

    static ExpectedDefect parse(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 5) {
            throw new IllegalArgumentException("Se esperaban 5 campos separados por ';': " + line);
        }
        return new ExpectedDefect(fields[0], fields[1], fields[2], fields[3], fields[4]);
    }
}
