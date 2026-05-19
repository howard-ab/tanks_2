package com.example.hw2;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class ActiveRequests {
    private final AtomicBoolean accepting = new AtomicBoolean(true);
    private final AtomicInteger active = new AtomicInteger(0);
    private final Object monitor = new Object();

    public boolean tryStart() {
        if (!accepting.get()) {
            return false;
        }
        active.incrementAndGet();
        if (!accepting.get()) {
            finish();
            return false;
        }
        return true;
    }

    public void finish() {
        int current = active.decrementAndGet();
        if (current <= 0) {
            synchronized (monitor) {
                monitor.notifyAll();
            }
        }
    }

    public void stopAccepting() {
        accepting.set(false);
    }

    public boolean awaitDrained(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.nanoTime() + unit.toNanos(timeout);
        synchronized (monitor) {
            while (active.get() > 0) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    return false;
                }
                TimeUnit.NANOSECONDS.timedWait(monitor, remaining);
            }
            return true;
        }
    }
}
