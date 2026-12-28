package togo.java.util.concurrent.locks;

import java.util.ArrayDeque;
import java.util.concurrent.TimeUnit;

/** Always fair: whoever came first gets it first. */
public class ReentrantLock implements Lock {

    private final ArrayDeque<Object> line = new ArrayDeque<>();
    private Thread owner;
    private int holds;

    public ReentrantLock() {
    }

    public ReentrantLock(boolean fair) {
    }

    @Override
    public void lock() {
        boolean interrupted = false;
        while (true) {
            try {
                take(-1);
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void lockInterruptibly() throws InterruptedException {
        take(-1);
    }

    /** @param ms how long to wait, or -1 */
    private synchronized boolean take(long ms) throws InterruptedException {
        var me = Thread.currentThread();
        if (owner == me) {
            holds++;
            return true;
        }
        if (owner != null || !line.isEmpty()) {
            long until = System.currentTimeMillis() + ms;
            var turn = new Object();
            line.add(turn);
            try {
                while (owner != null || line.peek() != turn) {
                    long left = until - System.currentTimeMillis();
                    if (ms >= 0 && left <= 0) {
                        return false;
                    }
                    if (ms < 0) {
                        wait();
                    } else {
                        wait(left);
                    }
                }
            } finally {
                line.remove(turn);
                notifyAll();
            }
        }
        owner = me;
        holds = 1;
        return true;
    }

    @Override
    public synchronized boolean tryLock() {
        var me = Thread.currentThread();
        if (owner != null && owner != me) {
            return false;
        }
        owner = me;
        holds++;
        return true;
    }

    @Override
    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
        return take(Math.max(0, unit.toMillis(time)));
    }

    @Override
    public synchronized void unlock() {
        if (owner != Thread.currentThread()) {
            throw new IllegalMonitorStateException();
        }
        if (--holds == 0) {
            owner = null;
            notifyAll();
        }
    }

    public synchronized boolean isLocked() {
        return owner != null;
    }

    public synchronized boolean isHeldByCurrentThread() {
        return owner == Thread.currentThread();
    }

    @Override
    public Condition newCondition() {
        return new Signal();
    }

    private final class Signal implements Condition {

        private final ArrayDeque<boolean[]> waits = new ArrayDeque<>();

        private boolean pause(long ms) throws InterruptedException {
            var called = new boolean[1];
            int held;
            synchronized (ReentrantLock.this) {
                if (owner != Thread.currentThread()) {
                    throw new IllegalMonitorStateException();
                }
                held = holds;
                holds = 1;
                waits.add(called);
                unlock();
                try {
                    long until = System.currentTimeMillis() + ms;
                    while (!called[0]) {
                        long left = until - System.currentTimeMillis();
                        if (ms >= 0 && left <= 0) {
                            break;
                        }
                        if (ms < 0) {
                            ReentrantLock.this.wait();
                        } else {
                            ReentrantLock.this.wait(left);
                        }
                    }
                } finally {
                    waits.remove(called);
                    lock();
                    holds = held;
                }
            }
            return called[0];
        }

        @Override
        public void await() throws InterruptedException {
            pause(-1);
        }

        @Override
        public boolean await(long time, TimeUnit unit) throws InterruptedException {
            return pause(Math.max(0, unit.toMillis(time)));
        }

        @Override
        public long awaitNanos(long ns) throws InterruptedException {
            long until = System.nanoTime() + ns;
            pause(Math.max(0, ns / 1_000_000));
            return until - System.nanoTime();
        }

        @Override
        public void signal() {
            synchronized (ReentrantLock.this) {
                var first = waits.poll();
                if (first != null) {
                    first[0] = true;
                    ReentrantLock.this.notifyAll();
                }
            }
        }

        @Override
        public void signalAll() {
            synchronized (ReentrantLock.this) {
                waits.forEach(w -> w[0] = true);
                waits.clear();
                ReentrantLock.this.notifyAll();
            }
        }
    }
}
