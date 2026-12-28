package togo.java.util.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class FutureTask<V> implements Runnable, Future<V> {

    private Callable<V> work;
    private Thread runs;
    private V result;
    private Throwable failed;
    private boolean done, cancelled;

    public FutureTask(Callable<V> work) {
        this.work = work;
    }

    public FutureTask(Runnable work, V result) {
        this(() -> {
            work.run();
            return result;
        });
    }

    @Override
    public void run() {
        synchronized (this) {
            if (done || runs != null) {
                return;
            }
            runs = Thread.currentThread();
        }
        V value = null;
        Throwable problem = null;
        try {
            value = work.call();
        } catch (Throwable e) {
            problem = e;
        }
        finish(value, problem);
    }

    private void finish(V value, Throwable problem) {
        synchronized (this) {
            if (done) {
                return;
            }
            result = value;
            failed = problem;
            done = true;
            work = null;
            runs = null;
            notifyAll();
        }
        done();
    }

    protected void done() {
    }

    @Override
    public boolean cancel(boolean interrupt) {
        synchronized (this) {
            if (done) {
                return false;
            }
            cancelled = done = true;
            if (interrupt && runs != null) {
                runs.interrupt();
            }
            notifyAll();
        }
        done();
        return true;
    }

    @Override
    public synchronized boolean isCancelled() {
        return cancelled;
    }

    @Override
    public synchronized boolean isDone() {
        return done;
    }

    @Override
    public synchronized V get() throws InterruptedException, ExecutionException {
        while (!done) {
            wait();
        }
        return answer();
    }

    @Override
    public synchronized V get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        long until = System.nanoTime() + unit.toNanos(time);
        while (!done) {
            long left = (until - System.nanoTime()) / 1_000_000;
            if (left <= 0) {
                throw new TimeoutException();
            }
            wait(left);
        }
        return answer();
    }

    private V answer() throws ExecutionException {
        if (cancelled) {
            throw new CancellationException();
        }
        if (failed != null) {
            throw new ExecutionException(failed);
        }
        return result;
    }
}
