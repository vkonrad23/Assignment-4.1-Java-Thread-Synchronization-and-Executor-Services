package com.example.threading;

/**
 * Simple deadlock: two threads lock {@code a} then {@code b} vs {@code b} then {@code a}.
 * <p>
 * Run this program; it hangs. While it is stuck, in another terminal run {@code jps -l} to find
 * the process id, then {@code jstack} with that id: both worker threads appear BLOCKED, each
 * waiting on a monitor held by the other. You can also use {@code jconsole}, attach to the local
 * process, and inspect the Threads tab.
 */
public final class Deadlock {

    private static final Object lockA = new Object();
    private static final Object lockB = new Object();

    public static void main(String[] args) throws InterruptedException {
        Thread t1 = new Thread(() -> {
            synchronized (lockA) {
                sleepBriefly();
                synchronized (lockB) {
                    System.out.println("t1: both locks");
                }
            }
        }, "deadlock-t1-A-then-B");

        Thread t2 = new Thread(() -> {
            synchronized (lockB) {
                sleepBriefly();
                synchronized (lockA) {
                    System.out.println("t2: both locks");
                }
            }
        }, "deadlock-t2-B-then-A");

        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    private static void sleepBriefly() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
