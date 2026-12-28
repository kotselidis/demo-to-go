package togo.java.lang;

import java.util.concurrent.ThreadFactory;

public interface Thread_Builder {

    Thread_Builder name(String name);

    Thread_Builder name(String prefix, long first);

    Thread_Builder uncaughtExceptionHandler(Thread.UncaughtExceptionHandler handler);

    Thread unstarted(Runnable work);

    Thread start(Runnable work);

    ThreadFactory factory();
}
