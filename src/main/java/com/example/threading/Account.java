package com.example.threading;

import java.util.concurrent.CountDownLatch;

/**
 * Classic shared {@code Account}: synchronized deposit / withdraw with concurrent access.
 */
public final class Account {

    private int balance;

    public Account(int initial) {
        this.balance = initial;
    }

    public synchronized void deposit(int amount) {
        balance += amount;
    }

    public synchronized boolean withdraw(int amount) {
        if (balance < amount) {
            return false;
        }
        balance -= amount;
        return true;
    }

    public synchronized int getBalance() {
        return balance;
    }

    public static void main(String[] args) throws InterruptedException {
        Account acc = new Account(1_000);
        int iterations = 50_000;
        CountDownLatch done = new CountDownLatch(2);

        Thread t1 = new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                acc.deposit(1);
            }
            done.countDown();
        }, "depositor");

        Thread t2 = new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                acc.withdraw(1);
            }
            done.countDown();
        }, "withdrawer");

        t1.start();
        t2.start();
        done.await();
        System.out.println("Final balance (expect 1000): " + acc.getBalance());
    }
}
