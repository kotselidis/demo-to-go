package togo.java.util.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/** Threads that share the work. In a browser they take turns, and all of them run on one core. */
public class ThreadPoolExecutor implements ExecutorService {

    private final int core, most;
    private final BlockingQueue<Runnable> queue;
    private final ThreadFactory factory;
    private final List<Thread> threads = new ArrayList<>();
    private int idle;
    private boolean ends;

    public ThreadPoolExecutor(int core, int most, long patience, TimeUnit unit, BlockingQueue<Runnable> queue) {
        this(core, most, patience, unit, queue, Executors.defaultThreadFactory());
    }

    public ThreadPoolExecutor(int core, int most, long patience, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory factory) {
        this.core = core;
        this.most = most;
        this.queue = queue;
        this.factory = factory;
    }

    @Override
    public synchronized void execute(Runnable work) {
        if (ends) {
            throw new RejectedExecutionException("The executor was shut down");
        }
        if (!queue.offer(work)) {
            if (threads.size() >= most) {
                throw new RejectedExecutionException("The queue is full");
            }
            begin(work);
            return;
        }
        if (queue.size() <= idle) {
            notifyAll();
        } else if (threads.size() < Math.max(1, core)) {
            begin(null);
        }
    }

    private void begin(Runnable first) {
        var thread = factory.newThread(() -> work(first));
        threads.add(thread);
        thread.start();
    }

    private void work(Runnable next) {
        try {
            while (true) {
                if (next != null) {
                    next.run();
                }
                synchronized (this) {
                    while ((next = queue.poll()) == null) {
                        if (ends) {
                            return;
                        }
                        idle++;
                        try {
                            wait();
                        } catch (InterruptedException e) { // the loop sees whether this is the end
                        } finally {
                            idle--;
                        }
                    }
                }
            }
        } finally {
            synchronized (this) {
                threads.remove(Thread.currentThread());
                notifyAll();
            }
        }
    }

    @Override
    public synchronized void shutdown() {
        ends = true;
        notifyAll();
    }

    @Override
    public synchronized List<Runnable> shutdownNow() {
        var left = new ArrayList<Runnable>();
        queue.drainTo(left);
        shutdown();
        threads.forEach(Thread::interrupt);
        return left;
    }

    @Override
    public synchronized boolean isShutdown() {
        return ends;
    }

    @Override
    public synchronized boolean isTerminated() {
        return ends && threads.isEmpty();
    }

    @Override
    public synchronized boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
        long until = System.currentTimeMillis() + unit.toMillis(time);
        while (!isTerminated()) {
            long left = until - System.currentTimeMillis();
            if (left <= 0) {
                return false;
            }
            wait(left);
        }
        return true;
    }

    public BlockingQueue<Runnable> getQueue() {
        return queue;
    }

    public int getActiveCount() {
        return threads.size() - idle;
    }
}
