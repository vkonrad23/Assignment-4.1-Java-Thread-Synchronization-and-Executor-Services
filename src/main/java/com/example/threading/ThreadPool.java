package com.example.threading;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed thread pool executing many short tasks.
 */
public final class ThreadPool {

    public static void main(String[] args) throws InterruptedException {
        int poolSize = 4;
        int tasks = 20;
        AtomicInteger sum = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(poolSize);
        try {
            for (int i = 1; i <= tasks; i++) {
                final int n = i;
                pool.submit(() -> {
                    int square = n * n;
                    sum.addAndGet(square);
                    System.out.println(Thread.currentThread().getName() + " computed " + n + "^2=" + square);
                });
            }
        } finally {
            pool.shutdown();
            if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        }

        int expected = tasks * (tasks + 1) * (2 * tasks + 1) / 6;
        System.out.println("Sum of squares 1.." + tasks + " (expect " + expected + "): " + sum.get());
    }
}
