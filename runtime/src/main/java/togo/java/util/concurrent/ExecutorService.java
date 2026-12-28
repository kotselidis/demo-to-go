package togo.java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public interface ExecutorService extends Executor, AutoCloseable {

    void shutdown();

    List<Runnable> shutdownNow();

    boolean isShutdown();

    boolean isTerminated();

    boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException;

    default <T> Future<T> submit(Callable<T> work) {
        var task = new FutureTask<T>(work);
        execute(task);
        return task;
    }

    default <T> Future<T> submit(Runnable work, T result) {
        var task = new FutureTask<T>(work, result);
        execute(task);
        return task;
    }

    default Future<?> submit(Runnable work) {
        return submit(work, null);
    }

    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> all) throws InterruptedException {
        var futures = new ArrayList<Future<T>>();
        for (var work : all) {
            futures.add(submit(work));
        }
        for (var f : futures) {
            try {
                f.get();
            } catch (ExecutionException | RuntimeException e) { // whoever asks for the result hears of it
            }
        }
        return futures;
    }

    @Override
    default void close() {
        shutdown();
        try {
            while (!awaitTermination(1, TimeUnit.DAYS)) {
            }
        } catch (InterruptedException e) {
            shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
