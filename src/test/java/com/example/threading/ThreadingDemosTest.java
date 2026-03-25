package com.example.threading;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreadingDemosTest {

    @Test
    void firstThread_printsWorkerSteps() throws Exception {
        String out = captureStdout(() -> FirstThread.main(new String[0]));
        assertTrue(out.contains("Worker: step 5"));
        assertTrue(out.contains("Main: worker finished"));
    }

    @Test
    void account_preservesBalance() throws Exception {
        String out = captureStdout(() -> Account.main(new String[0]));
        assertTrue(out.contains("1000"));
    }

    @Test
    void synchronization_preservesTotalWealth() throws Exception {
        String out = captureStdout(() -> Synchronization.main(new String[0]));
        assertTrue(out.contains("50000"));
    }

    @Test
    void locks_preservesBalance() throws Exception {
        String out = captureStdout(() -> Locks.main(new String[0]));
        assertTrue(out.contains("1000"));
    }

    @Test
    void threadsShareData_reachesExpectedCounter() throws Exception {
        String out = captureStdout(() -> ThreadsShareData.main(new String[0]));
        assertTrue(out.contains("1000000"));
    }

    @Test
    void threadPool_sumOfSquares() throws Exception {
        String out = captureStdout(() -> ThreadPool.main(new String[0]));
        assertTrue(out.contains("2870"));
    }

    @Test
    void musicThread_stopsWhenStdinClosed() throws Exception {
        PrintStream oldOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        System.setIn(new ByteArrayInputStream("\n".getBytes(StandardCharsets.UTF_8)));
        try {
            MusicThread.main(new String[0]);
        } finally {
            System.setOut(oldOut);
        }
        String out = captured.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("Stopped."));
    }

    private static String captureStdout(IoRunnable r) throws Exception {
        PrintStream old = System.out;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));
        try {
            r.run();
            return baos.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(old);
        }
    }

    @FunctionalInterface
    private interface IoRunnable {
        void run() throws Exception;
    }
}
