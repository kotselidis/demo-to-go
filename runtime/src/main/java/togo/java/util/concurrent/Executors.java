package togo.java.util.concurrent;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public final class Executors {

    private Executors() {
    }

    public static ThreadFactory defaultThreadFactory() {
        return Thread::new;
    }

    public static ExecutorService newSingleThreadExecutor() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory factory) {
        return newFixedThreadPool(1, factory);
    }

    public static ExecutorService newFixedThreadPool(int threads) {
        return newFixedThreadPool(threads, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int threads, ThreadFactory factory) {
        return new ThreadPoolExecutor(threads, threads, 0, TimeUnit.SECONDS, new LinkedBlockingDeque<>(), factory);
    }

    public static ExecutorService newCachedThreadPool() {
        return newFixedThreadPool(Integer.MAX_VALUE);
    }

    public static ExecutorService newCachedThreadPool(ThreadFactory factory) {
        return newFixedThreadPool(Integer.MAX_VALUE, factory);
    }

    public static ExecutorService newVirtualThreadPerTaskExecutor() {
        return newCachedThreadPool();
    }

    public static ExecutorService newThreadPerTaskExecutor(ThreadFactory factory) {
        return newCachedThreadPool(factory);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
        return newScheduledThreadPool(1);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory factory) {
        return newScheduledThreadPool(1, factory);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int threads) {
        return newScheduledThreadPool(threads, defaultThreadFactory());
    }

    public static ScheduledExecutorService newScheduledThreadPool(int threads, ThreadFactory factory) {
        return new Scheduled(threads, factory);
    }

    private static final class Scheduled extends ThreadPoolExecutor implements ScheduledExecutorService {

        Scheduled(int threads, ThreadFactory factory) {
            super(threads, threads, 0, TimeUnit.SECONDS, new LinkedBlockingDeque<>(), factory);
        }

        @Override
        public ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit) {
            return repeat(work, unit.toMillis(delay), 0, false);
        }

        @Override
        public ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long first, long every, TimeUnit unit) {
            return repeat(work, unit.toMillis(first), unit.toMillis(every), true);
        }

        @Override
        public ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long first, long every, TimeUnit unit) {
            return repeat(work, unit.toMillis(first), unit.toMillis(every), false);
        }

        /** @param every 0 for only once @param steady whether the time that the work takes is part of the pause */
        private ScheduledFuture<?> repeat(Runnable work, long first, long every, boolean steady) {
            var all = new Repeated();
            var clock = new Thread(() -> {
                try {
                    long due = System.currentTimeMillis() + first;
                    while (!isShutdown() && !all.isDone()) {
                        Thread.sleep(Math.max(0, due - System.currentTimeMillis()));
                        if (isShutdown() || all.isDone()) {
                            return;
                        }
                        try {
                            submit(work).get();
                        } catch (java.util.concurrent.ExecutionException e) { // as in Java, it is not run again
                            all.fail(e.getCause());
                            return;
                        }
                        if (every == 0) {
                            all.run();
                            return;
                        }
                        due = steady ? due + every : System.currentTimeMillis() + every;
                    }
                } catch (InterruptedException | java.util.concurrent.RejectedExecutionException e) { // the end
                }
            });
            clock.start();
            return all;
        }
    }

    private static final class Repeated extends FutureTask<Object> implements ScheduledFuture<Object> {

        private static final class Problem {
            Throwable is;
        }

        private final Problem problem;

        Repeated() {
            this(new Problem());
        }

        private Repeated(Problem problem) {
            super(() -> {
                if (problem.is instanceof Exception e) {
                    throw e;
                }
                if (problem.is instanceof Error e) {
                    throw e;
                }
                return null;
            });
            this.problem = problem;
        }

        void fail(Throwable why) {
            problem.is = why;
            run();
        }
    }
}
