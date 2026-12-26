package io.github.vvalotto.softwarelimpio.codeguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.vvalotto.softwarelimpio.core.AnalysisReport;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

class CodeGuardTest {

    private static final List<Path> FILES = List.of(Path.of("A.java"));

    @Test
    void preCommitRunsOnlyHighPriorityChecks() {
        CodeGuard codeGuard =
                new CodeGuard(CodeGuardConfig.defaults(), List.of(engine("e", 4, 1, 3)));

        assertEquals(List.of("e1", "e3"), run(codeGuard, AnalysisType.PRE_COMMIT).checksRun());
        assertEquals(List.of("e4"), run(codeGuard, AnalysisType.PRE_COMMIT).checksSkipped());
        assertEquals(List.of("e1", "e3", "e4"), run(codeGuard, AnalysisType.FULL).checksRun());
    }

    @Test
    void skipsDisabledChecks() {
        CodeGuardConfig config =
                new CodeGuardConfig(
                        10, 15, 100, List.of(), List.of(), Map.of("e1", false), Set.of());

        AnalysisReport report =
                run(new CodeGuard(config, List.of(engine("e", 1, 2))), AnalysisType.FULL);

        assertEquals(List.of("e2"), report.checksRun());
        assertEquals(List.of("e1"), report.checksSkipped());
    }

    @Test
    void startsNothingElseOnceTheBudgetIsSpent() {
        CheckEngine slow =
                new FakeEngine("lento", List.of(new CheckInfo("lento1", 1)), () -> sleep(60));
        CodeGuard codeGuard =
                new CodeGuard(CodeGuardConfig.defaults(), List.of(engine("e", 2), slow));

        AnalysisReport report =
                codeGuard.run(FILES, AnalysisType.FULL, Optional.of(Duration.ofMillis(50)));

        assertEquals(List.of("lento1"), report.checksRun());
        assertEquals(List.of("e2"), report.checksSkipped());
    }

    @Test
    void aBrokenToolMakesTheAnalysisIncompleteWithoutStoppingTheRest() {
        CheckEngine broken =
                new FakeEngine(
                        "rota",
                        List.of(new CheckInfo("rota1", 1)),
                        () -> {
                            throw new IllegalStateException("se rompió");
                        });

        AnalysisReport report =
                run(
                        new CodeGuard(CodeGuardConfig.defaults(), List.of(broken, engine("e", 2))),
                        AnalysisType.FULL);

        assertFalse(report.isComplete());
        assertEquals("se rompió", report.failures().get(0).message());
        assertEquals(List.of("rota1", "e2"), report.checksRun());
    }

    private static AnalysisReport run(CodeGuard codeGuard, AnalysisType type) {
        return codeGuard.run(FILES, type, Optional.empty());
    }

    private static CheckEngine engine(String name, int... priorities) {
        List<CheckInfo> checks =
                java.util.Arrays.stream(priorities)
                        .mapToObj(priority -> new CheckInfo(name + priority, priority))
                        .toList();
        return new FakeEngine(name, checks, () -> {});
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private record FakeEngine(String name, List<CheckInfo> checks, Runnable action)
            implements CheckEngine {

        @Override
        public EngineResult analyze(
                List<Path> files, Set<String> selected, CodeGuardConfig config) {
            action.run();
            return new EngineResult(List.of(), List.of());
        }
    }
}
