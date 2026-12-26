package io.github.vvalotto.softwarelimpio.codeguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class PreCommitHookTest {

    private static final Path JAR = Path.of("/opt/code guard/d'agua.jar");

    @TempDir private Path root;

    private Path repository;

    @BeforeEach
    void createRepository() throws IOException, InterruptedException {
        repository = Files.createDirectories(root.resolve("repo/src")).getParent();
        git("init", "--quiet");
        git("config", "core.hooksPath", ".git/hooks");
    }

    @Test
    void installsAnExecutableHookFromAnyFolderAndCanRepeatIt() throws IOException {
        PreCommitHook.install(repository.resolve("src"), JAR);
        Path hook = PreCommitHook.install(repository, JAR);

        assertEquals(repository.toRealPath().resolve(".git/hooks/pre-commit"), hook);
        assertTrue(Files.isExecutable(hook));
        assertTrue(Files.readString(hook).contains("jar='/opt/code guard/d'\\''agua.jar'"));
    }

    @Test
    void neverReplacesAnotherHook() throws IOException {
        Path hook = repository.resolve(".git/hooks/pre-commit");
        Files.createDirectories(hook.getParent());
        Files.writeString(hook, "#!/bin/sh\n");

        assertThrows(IllegalStateException.class, () -> PreCommitHook.install(repository, JAR));
        assertEquals("#!/bin/sh\n", Files.readString(hook));
    }

    @Test
    void doesNotTouchHooksSharedWithOtherRepositories() throws Exception {
        Path shared = root.resolve("compartidos");
        git("config", "core.hooksPath", shared.toString());

        assertThrows(IllegalStateException.class, () -> PreCommitHook.install(repository, JAR));
        assertTrue(Files.notExists(shared));
    }

    @Test
    void needsAGitRepository() {
        assertThrows(IllegalStateException.class, () -> PreCommitHook.install(root, JAR));
    }

    private void git(String... arguments) throws IOException, InterruptedException {
        String[] command = new String[arguments.length + 3];
        command[0] = "git";
        command[1] = "-C";
        command[2] = repository.toString();
        System.arraycopy(arguments, 0, command, 3, arguments.length);
        assertEquals(0, new ProcessBuilder(command).start().waitFor());
    }
}
