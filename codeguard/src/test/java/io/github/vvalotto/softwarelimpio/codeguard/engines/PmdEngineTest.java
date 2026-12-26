package io.github.vvalotto.softwarelimpio.codeguard.engines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.vvalotto.softwarelimpio.codeguard.CodeGuardConfig;
import io.github.vvalotto.softwarelimpio.codeguard.EngineResult;
import io.github.vvalotto.softwarelimpio.core.Finding;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

class PmdEngineTest {

    @TempDir private Path root;

    @Test
    void everyFixedRuleFindsItsDefect() throws IOException {
        List<Finding> findings =
                analyze(
                        Set.of("security", "imports", "dead_code", "general_rules"),
                        """
                        import java.math.BigDecimal;
                        import java.util.List;
                        import javax.crypto.spec.IvParameterSpec;
                        import javax.crypto.spec.SecretKeySpec;

                        class A implements Runnable {
                            private int sinUso;

                            private void nadieMeLlama() {}

                            public void run() {}

                            public boolean equals(A otro) {
                                return true;
                            }

                            Object claves() {
                                IvParameterSpec iv = new IvParameterSpec(new byte[] {1, 2});
                                return new Object[] {iv, new SecretKeySpec("x".getBytes(), "AES")};
                            }

                            BigDecimal precio() {
                                return new BigDecimal(0.1);
                            }

                            boolean comparar(String a, double d) {
                                int ociosa = 1;
                                if (a != null || a.equals("x")) {
                                    return d == Double.NaN;
                                }
                                return a == "hola" || a.equals(null);
                            }

                            void bucles(int limite) {
                                limite = 3;
                                for (int i = 0; i < limite; i++) {
                                    for (int j = 0; j < limite; i++) {
                                        run();
                                    }
                                }
                                if (true) {
                                    run();
                                }
                                if (limite > 1) {
                                    run();
                                } else {
                                    run();
                                }
                                switch (limite) {
                                    case 1:
                                        run();
                                    default:
                                        bucles(1);
                                }
                            }

                            boolean mayor(int a) {
                                if (a > 1) {
                                    return true;
                                } else {
                                    return false;
                                }
                            }

                            int excepciones() {
                                try {
                                    run();
                                } catch (IllegalStateException e) {
                                } catch (IllegalArgumentException e) {
                                    e.printStackTrace();
                                } catch (RuntimeException e) {
                                    throw new IllegalStateException("otra");
                                } finally {
                                    return 1;
                                }
                            }

                            void cerrar() {
                                try {
                                    run();
                                } finally {
                                    throw new IllegalStateException("tapa");
                                }
                            }
                        }

                        class B {
                            @Override
                            public boolean equals(Object otro) {
                                return this == otro;
                            }
                        }
                        """);

        Set<String> found = findings.stream().map(Finding::message).collect(Collectors.toSet());
        Set<String> missing =
                PmdRule.FIXED.stream()
                        .filter(rule -> found.stream().noneMatch(message -> isAbout(rule, message)))
                        .map(PmdRule::name)
                        .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of(), missing);
        assertTrue(found.contains("Nadie llama al método privado 'nadieMeLlama()'."));
        assertTrue(found.contains("El import 'java.util.List' sobra."));
        assertTrue(found.contains("Falta @Override en el método 'run()'."), found::toString);
    }

    @Test
    void anExplainedEmptyCatchIsNotAFinding() throws IOException {
        assertEquals(
                List.of(),
                analyze(
                        Set.of("general_rules"),
                        """
                        class A {
                            void a() {
                                try {
                                    a();
                                } catch (IllegalStateException e) {
                                    // No importa: se reintenta.
                                }
                            }
                        }
                        """));
    }

    private static boolean isAbout(PmdRule rule, String message) {
        String[] parts = rule.message().split("%s", 2);
        return message.startsWith(parts[0]) && message.endsWith(parts[parts.length - 1]);
    }

    private List<Finding> analyze(Set<String> checks, String code) throws IOException {
        Path file = Files.writeString(root.resolve("A.java"), code);
        EngineResult result =
                new PmdEngine().analyze(List.of(file), checks, CodeGuardConfig.defaults());
        assertEquals(List.of(), result.failures());
        return result.findings();
    }
}
