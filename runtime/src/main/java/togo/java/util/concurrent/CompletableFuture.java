package togo.java.util.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class CompletableFuture<T> implements Future<T>, CompletionStage<T> {

    private T result;
    private Throwable failed;
    private boolean done;
    private List<Runnable> next = new ArrayList<>();

    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> work) {
        return supplyAsync(work, r -> new Thread(r).start());
    }

    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> work, Executor by) {
        var f = new CompletableFuture<T>();
        by.execute(() -> {
            try {
                f.complete(work.get());
            } catch (Throwable e) {
                f.completeExceptionally(wrapped(e));
            }
        });
        return f;
    }

    public static CompletableFuture<Void> runAsync(Runnable work) {
        return supplyAsync(() -> {
            work.run();
            return null;
        });
    }

    public static CompletableFuture<Void> runAsync(Runnable work, Executor by) {
        return supplyAsync(() -> {
            work.run();
            return null;
        }, by);
    }

    public static <T> CompletableFuture<T> completedFuture(T value) {
        var f = new CompletableFuture<T>();
        f.complete(value);
        return f;
    }

    public static <T> CompletableFuture<T> failedFuture(Throwable why) {
        var f = new CompletableFuture<T>();
        f.completeExceptionally(why);
        return f;
    }

    public static CompletableFuture<Void> allOf(CompletableFuture<?>... all) {
        var whole = new CompletableFuture<Void>();
        int[] left = {all.length};
        if (all.length == 0) {
            whole.complete(null);
        }
        Throwable[] problem = {null};
        for (var one : all) {
            one.then(() -> {
                if (one.failed != null) {
                    problem[0] = one.failed;
                }
                if (--left[0] == 0) {
                    whole.finish(null, problem[0] == null ? null : wrapped(problem[0]));
                }
            });
        }
        return whole;
    }

    private static Throwable wrapped(Throwable e) {
        return e instanceof CompletionException ? e : new CompletionException(e);
    }

    private boolean finish(T value, Throwable why) {
        List<Runnable> all;
        synchronized (this) {
            if (done) {
                return false;
            }
            done = true;
            result = value;
            failed = why;
            all = next;
            next = null;
            notifyAll();
        }
        all.forEach(Runnable::run);
        return true;
    }

    private void then(Runnable work) {
        synchronized (this) {
            if (!done) {
                next.add(work);
                return;
            }
        }
        work.run();
    }

    public boolean complete(T value) {
        return finish(value, null);
    }

    public boolean completeExceptionally(Throwable why) {
        return finish(null, why);
    }

    public <U> CompletableFuture<U> handle(BiFunction<? super T, Throwable, ? extends U> what) {
        var f = new CompletableFuture<U>();
        then(() -> {
            try {
                f.complete(what.apply(result, failed));
            } catch (Throwable e) {
                f.completeExceptionally(wrapped(e));
            }
        });
        return f;
    }

    public <U> CompletableFuture<U> thenApply(Function<? super T, ? extends U> what) {
        var f = new CompletableFuture<U>();
        then(() -> {
            if (failed != null) {
                f.completeExceptionally(wrapped(failed));
                return;
            }
            try {
                f.complete(what.apply(result));
            } catch (Throwable e) {
                f.completeExceptionally(wrapped(e));
            }
        });
        return f;
    }

    public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> what) {
        return thenApply(what);
    }

    public CompletableFuture<Void> thenAccept(Consumer<? super T> what) {
        return thenApply(v -> {
            what.accept(v);
            return null;
        });
    }

    public CompletableFuture<Void> thenRun(Runnable what) {
        return thenApply(v -> {
            what.run();
            return null;
        });
    }

    public <U> CompletableFuture<U> thenCompose(Function<? super T, ? extends CompletionStage<U>> what) {
        var f = new CompletableFuture<U>();
        thenApply(what).then2(f);
        return f;
    }

    private <U> void then2(CompletableFuture<U> to) {
        then(() -> {
            if (failed != null) {
                to.completeExceptionally(failed);
            } else {
                @SuppressWarnings("unchecked")
                var inner = (CompletableFuture<U>) result;
                inner.then(() -> to.finish(inner.result, inner.failed));
            }
        });
    }

    public CompletableFuture<T> whenComplete(BiConsumer<? super T, ? super Throwable> what) {
        var f = new CompletableFuture<T>();
        then(() -> {
            Throwable why = failed;
            try {
                what.accept(result, failed);
            } catch (Throwable e) {
                why = why == null ? e : why;
            }
            f.finish(result, why == null ? null : wrapped(why));
        });
        return f;
    }

    public CompletableFuture<T> exceptionally(Function<Throwable, ? extends T> what) {
        return handle((v, e) -> e == null ? v : what.apply(e));
    }

    @Override
    public synchronized boolean isDone() {
        return done;
    }

    public synchronized boolean isCompletedExceptionally() {
        return done && failed != null;
    }

    @Override
    public boolean cancel(boolean interrupt) {
        return completeExceptionally(new CancellationException());
    }

    @Override
    public synchronized boolean isCancelled() {
        return failed instanceof CancellationException;
    }

    public T join() {
        synchronized (this) {
            while (!done) {
                try {
                    wait();
                } catch (InterruptedException e) { // goes on waiting
                }
            }
        }
        if (failed instanceof CancellationException e) {
            throw e;
        }
        if (failed != null) {
            throw (CompletionException) wrapped(failed);
        }
        return result;
    }

    public synchronized T getNow(T otherwise) {
        return done ? join() : otherwise;
    }

    @Override
    public synchronized T get() throws InterruptedException, ExecutionException {
        while (!done) {
            wait();
        }
        return answer();
    }

    @Override
    public synchronized T get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        long until = System.currentTimeMillis() + unit.toMillis(time);
        while (!done) {
            long left = until - System.currentTimeMillis();
            if (left <= 0) {
                throw new TimeoutException();
            }
            wait(left);
        }
        return answer();
    }

    private T answer() throws ExecutionException {
        if (failed instanceof CancellationException e) {
            throw e;
        }
        if (failed != null) {
            throw new ExecutionException(failed instanceof CompletionException && failed.getCause() != null ? failed.getCause() : failed);
        }
        return result;
    }

    public <U, V> CompletableFuture<V> thenCombine(CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends V> what) {
        return thenCompose(mine -> other.toCompletableFuture().<V>thenApply(theirs -> what.apply(mine, theirs)));
    }

    public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> what) {
        return thenAccept(what);
    }

    @Override
    public CompletableFuture<T> toCompletableFuture() {
        return this;
    }
}
