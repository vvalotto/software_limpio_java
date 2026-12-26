package io.github.vvalotto.softwarelimpio.architectanalyst.metrics;

import io.github.vvalotto.softwarelimpio.architectanalyst.model.ModuleModel;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Líneas cubiertas según un reporte XML de JaCoCo.
 *
 * @param covered líneas que ejecutó alguna prueba
 * @param missed líneas que no ejecutó ninguna
 */
record JacocoReport(long covered, long missed) {

    static final JacocoReport EMPTY = new JacocoReport(0, 0);

    /** Lugares donde lo dejan Maven y Gradle. */
    private static final List<Path> USUAL =
            List.of(
                    Path.of("target", "site", "jacoco", "jacoco.xml"),
                    Path.of("build", "reports", "jacoco", "test", "jacocoTestReport.xml"));

    /** Lee el reporte de un módulo. */
    static JacocoReport of(ModuleModel module) throws UnusableReportException {
        Path file =
                USUAL.stream()
                        .map(module.root()::resolve)
                        .filter(Files::isRegularFile)
                        .findFirst()
                        .orElseThrow(() ->
                                new UnusableReportException(
                                        ("el módulo '%s' no tiene un reporte XML de JaCoCo."
                                             + " Generalo o indicá uno con coverage_report_path")
                                                .formatted(module.root().getFileName())));
        return read(file, module.compiledAt());
    }

    /** Lee un reporte, que tiene que ser posterior a la compilación. */
    static JacocoReport read(Path file, Instant compiledAt) throws UnusableReportException {
        try {
            if (!Files.isRegularFile(file)) {
                throw new UnusableReportException("no existe " + file);
            }
            if (Files.getLastModifiedTime(file).toInstant().isBefore(compiledAt)) {
                throw new UnusableReportException(
                        file + " es anterior a la última compilación. Volvé a correr las pruebas");
            }
            try (InputStream content = Files.newInputStream(file)) {
                return parse(content);
            }
        } catch (IOException | XMLStreamException | NumberFormatException e) {
            throw new UnusableReportException(file + " no es un reporte XML de JaCoCo", e);
        }
    }

    JacocoReport plus(JacocoReport other) {
        return new JacocoReport(covered + other.covered, missed + other.missed);
    }

    double percent() throws UnusableReportException {
        if (covered + missed == 0) {
            throw new UnusableReportException("el reporte no tiene datos de líneas");
        }
        return 100.0 * covered / (covered + missed);
    }

    /** Los totales son los contadores que cuelgan de la raíz. */
    private static JacocoReport parse(InputStream content) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        // El reporte declara una DTD externa: no hace falta leerla.
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLStreamReader reader = factory.createXMLStreamReader(content);
        int depth = 0;
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                depth++;
                if (depth == 2
                        && reader.getLocalName().equals("counter")
                        && "LINE".equals(reader.getAttributeValue(null, "type"))) {
                    return new JacocoReport(
                            Long.parseLong(reader.getAttributeValue(null, "covered")),
                            Long.parseLong(reader.getAttributeValue(null, "missed")));
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                depth--;
            }
        }
        return EMPTY;
    }
}
