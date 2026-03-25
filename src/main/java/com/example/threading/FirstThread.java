package com.example.threading;

/**
 * Simple thread execution: start a worker thread and join from main.
 */
public final class FirstThread {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Main: before start, thread=" + Thread.currentThread().getName());

        Thread worker = new Thread(() -> {
            for (int i = 1; i <= 5; i++) {
                System.out.println("Worker: step " + i + " on " + Thread.currentThread().getName());
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "demo-worker");

        worker.start();
        System.out.println("Main: after start");
        worker.join();
        System.out.println("Main: worker finished");
    }
}
