package togo.java.util.concurrent;

import togo.java.util.Random;

/** All threads of the browser share one, because only one of them runs at a time. */
public final class ThreadLocalRandom extends Random {

    private static final ThreadLocalRandom THE_ONE = new ThreadLocalRandom();

    private ThreadLocalRandom() {
    }

    public static ThreadLocalRandom current() {
        return THE_ONE;
    }
}
