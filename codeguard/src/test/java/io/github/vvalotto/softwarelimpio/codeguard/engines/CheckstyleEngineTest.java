package io.github.vvalotto.softwarelimpio.codeguard.engines;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

class CheckstyleEngineTest {

    @TempDir private Path root;

    @Test
    void asksForJavadocOnlyWhereItAddsSomething() throws IOException {
        Path file =
                Files.writeString(
                        root.resolve("A.java"),
                        """
                        public class A {
                            private int Edad;

                            public A() {}

                            public int getEdad() {
                                return Edad;
                            }

                            public void setEdad(int edad) {
                                this.Edad = edad;
                            }

                            @Override
                            public String toString() {
                                return "";
                            }

                            void interno() {}

                            public void publico() {}

                            /** Documentado. */
                            public void documentado() {}
                        }
                        """);

        List<Integer> lines =
                new CheckstyleEngine()
                                .analyze(
                                        List.of(file),
                                        Set.of("javadoc"),
                                        CodeGuardConfig.defaults())
                                .findings()
                                .stream()
                                .map(finding -> finding.line())
                                .toList();

        assertEquals(List.of(1, 21), lines);
    }
}
