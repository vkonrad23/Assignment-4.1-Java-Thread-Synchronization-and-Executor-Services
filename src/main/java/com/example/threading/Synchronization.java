package com.example.threading;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

/**
 * More complex bank: multiple accounts and atomic transfers under a single bank lock.
 */
public final class Synchronization {

    private final int[] balances;
    private final Object lock = new Object();

    public Synchronization(int accountCount, int eachBalance) {
        balances = new int[accountCount];
        for (int i = 0; i < accountCount; i++) {
            balances[i] = eachBalance;
        }
    }

    public void transfer(int from, int to, int amount) {
        synchronized (lock) {
            if (from == to || amount <= 0) {
                return;
            }
            if (balances[from] < amount) {
                return;
            }
            balances[from] -= amount;
            balances[to] += amount;
        }
    }

    public int totalWealth() {
        synchronized (lock) {
            int sum = 0;
            for (int b : balances) {
                sum += b;
            }
            return sum;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        final int n = 5;
        final int perAccount = 10_000;
        Synchronization bank = new Synchronization(n, perAccount);
        int expected = n * perAccount;

        int threads = 8;
        int opsPerThread = 20_000;
        CountDownLatch latch = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            final int tid = t;
            new Thread(() -> {
                var rnd = ThreadLocalRandom.current();
                for (int i = 0; i < opsPerThread; i++) {
                    int from = rnd.nextInt(n);
                    int to = rnd.nextInt(n);
                    int amt = rnd.nextInt(1, 500);
                    bank.transfer(from, to, amt);
                }
                latch.countDown();
            }, "transfer-" + tid).start();
        }

        latch.await();
        int total = bank.totalWealth();
        System.out.println("Total wealth (should stay " + expected + "): " + total);
    }
}
