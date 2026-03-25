package com.example.threading;

import java.util.concurrent.CountDownLatch;

/**
 * Multiple threads share a mutable {@link SharedCounter}; methods are synchronized on the object.
 */
public final class ThreadsShareData {

    static final class SharedCounter {
        private int value;

        public synchronized void increment() {
            value++;
        }

        public synchronized int get() {
            return value;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        SharedCounter counter = new SharedCounter();
        int threads = 10;
        int each = 100_000;
        CountDownLatch latch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                for (int j = 0; j < each; j++) {
                    counter.increment();
                }
                latch.countDown();
            }, "inc-" + i).start();
        }

        latch.await();
        int expected = threads * each;
        System.out.println("Counter (expect " + expected + "): " + counter.get());
    }
}
