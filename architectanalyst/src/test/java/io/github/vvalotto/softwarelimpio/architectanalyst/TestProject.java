package io.github.vvalotto.softwarelimpio.architectanalyst;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

/** Un módulo Maven que las pruebas escriben y compilan. */
record TestProject(Path root) {

    /** Agrega un tipo; el nombre del archivo sale de su declaración. */
    TestProject type(String packageName, String name, String body) throws IOException {
        write(
                "src/main/java/" + packageName.replace('.', '/') + "/" + name + ".java",
                "package " + packageName + ";\n" + body);
        return this;
    }

    void write(String name, String content) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    /** Escribe un reporte de JaCoCo con una clase y su total, que son contadores distintos. */
    void coverage(int covered, int missed) throws IOException {
        write(
                "target/site/jacoco/jacoco.xml",
                """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
                <report name="demo"><package name="a"><counter type="LINE" missed="1" covered="0"/>
                </package><counter type="INSTRUCTION" missed="7" covered="7"/>
                <counter type="LINE" missed="%d" covered="%d"/></report>
                """
                        .formatted(missed, covered));
    }

    TestProject compile() throws IOException {
        Path classes = Files.createDirectories(root.resolve("target/classes"));
        List<String> arguments = new ArrayList<>(List.of("-d", classes.toString()));
        try (Stream<Path> files = Files.walk(root.resolve("src/main/java"))) {
            files.filter(file -> file.toString().endsWith(".java"))
                    .forEach(file -> arguments.add(file.toString()));
        }
        assertEquals(
                0,
                ToolProvider.getSystemJavaCompiler()
                        .run(null, null, null, arguments.toArray(String[]::new)));
        return this;
    }
}
