package com.example.threading;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Bank-style counter using {@link java.util.concurrent.locks.ReentrantLock}
 * with explicit lock / unlock and try/finally.
 */
public final class Locks {

    private int balance;
    private final ReentrantLock lock = new ReentrantLock(true);

    public void deposit(int amount) {
        lock.lock();
        try {
            balance += amount;
        } finally {
            lock.unlock();
        }
    }

    public boolean withdraw(int amount) {
        lock.lock();
        try {
            if (balance < amount) {
                return false;
            }
            balance -= amount;
            return true;
        } finally {
            lock.unlock();
        }
    }

    public int getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Locks acc = new Locks();
        acc.deposit(1_000);
        int iterations = 50_000;
        CountDownLatch done = new CountDownLatch(2);

        new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                acc.deposit(1);
            }
            done.countDown();
        }, "lock-deposit").start();

        new Thread(() -> {
            for (int i = 0; i < iterations; i++) {
                acc.withdraw(1);
            }
            done.countDown();
        }, "lock-withdraw").start();

        done.await();
        System.out.println("Final balance (expect 1000): " + acc.getBalance());
    }
}
