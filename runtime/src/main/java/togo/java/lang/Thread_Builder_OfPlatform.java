package togo.java.lang;

import java.util.concurrent.ThreadFactory;

/** All threads of the browser are alike: they take turns, and end with the page. */
public final class Thread_Builder_OfPlatform implements Thread_Builder {

    private String name;
    private long next = -1;
    private Thread.UncaughtExceptionHandler handler;

    @Override
    public Thread_Builder_OfPlatform name(String name) {
        this.name = name;
        next = -1;
        return this;
    }

    @Override
    public Thread_Builder_OfPlatform name(String prefix, long first) {
        this.name = prefix;
        next = first;
        return this;
    }

    public Thread_Builder_OfPlatform daemon() {
        return this;
    }

    public Thread_Builder_OfPlatform daemon(boolean on) {
        return this;
    }

    public Thread_Builder_OfPlatform priority(int priority) {
        return this;
    }

    @Override
    public Thread_Builder_OfPlatform uncaughtExceptionHandler(Thread.UncaughtExceptionHandler handler) {
        this.handler = handler;
        return this;
    }

    @Override
    public Thread unstarted(Runnable work) {
        var thread = new Thread(work);
        if (name != null) {
            thread.setName(next < 0 ? name : name + next++);
        }
        if (handler != null) {
            thread.setUncaughtExceptionHandler(handler);
        }
        return thread;
    }

    @Override
    public Thread start(Runnable work) {
        var thread = unstarted(work);
        thread.start();
        return thread;
    }

    @Override
    public ThreadFactory factory() {
        return this::unstarted;
    }
}
