package com.example.threading;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeadlockProcessTest {

    @Test
    void deadlockSubprocessRemainsAliveUntilDestroyed() throws Exception {
        String java = ProcessHandle.current()
                .info()
                .command()
                .orElseThrow(() -> new IllegalStateException("Cannot resolve java binary"));
        Path classes = Path.of("target", "classes").toAbsolutePath().normalize();
        ProcessBuilder pb = new ProcessBuilder(
                java,
                "-cp",
                classes.toString(),
                "com.example.threading.Deadlock");
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);

        Process p = pb.start();
        try {
            Thread.sleep(800);
            assertTrue(p.isAlive(), "Deadlock demo should still be running");
        } finally {
            p.destroyForcibly();
            assertTrue(p.waitFor(10, TimeUnit.SECONDS));
            assertFalse(p.isAlive());
        }
    }
}
