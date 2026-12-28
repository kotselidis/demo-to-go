package togo.java.util.concurrent;

import java.util.concurrent.TimeUnit;

public class Semaphore {

    private int free;

    public Semaphore(int free) {
        this.free = free;
    }

    public Semaphore(int free, boolean fair) {
        this(free);
    }

    public void acquire() throws InterruptedException {
        acquire(1);
    }

    public synchronized void acquire(int n) throws InterruptedException {
        while (free < n) {
            wait();
        }
        free -= n;
    }

    public synchronized void acquireUninterruptibly() {
        while (free < 1) {
            try {
                wait();
            } catch (InterruptedException e) { // goes on waiting
            }
        }
        free--;
    }

    public synchronized boolean tryAcquire() {
        if (free < 1) {
            return false;
        }
        free--;
        return true;
    }

    public synchronized boolean tryAcquire(long time, TimeUnit unit) throws InterruptedException {
        long until = System.currentTimeMillis() + unit.toMillis(time);
        while (free < 1) {
            long left = until - System.currentTimeMillis();
            if (left <= 0) {
                return false;
            }
            wait(left);
        }
        free--;
        return true;
    }

    public void release() {
        release(1);
    }

    public synchronized void release(int n) {
        free += n;
        notifyAll();
    }

    public synchronized int availablePermits() {
        return free;
    }
}
