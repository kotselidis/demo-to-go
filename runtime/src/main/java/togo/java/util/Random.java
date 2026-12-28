package togo.java.util;

import org.teavm.jso.JSBody;
import togo.java.util.random.RandomGenerator;

public class Random implements RandomGenerator {

    private static final long STEP = 0x5deece66dL, MOST = (1L << 48) - 1;
    private static int made;

    private long seed;
    private double second;
    private boolean hasSecond;

    public Random() {
        this((long) (chance() * 0x1p53) ^ System.nanoTime() << 11 ^ made++);
    }

    public Random(long seed) {
        setSeed(seed);
    }

    @JSBody(script = "return Math.random();")
    private static native double chance();

    public void setSeed(long seed) {
        this.seed = (seed ^ STEP) & MOST;
        hasSecond = false;
    }

    protected int next(int bits) {
        seed = seed * STEP + 11 & MOST;
        return (int) (seed >>> 48 - bits);
    }

    @Override
    public int nextInt() {
        return next(32);
    }

    @Override
    public int nextInt(int to) {
        if (to <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        int r = next(31);
        if ((to & to - 1) == 0) {
            return (int) (to * (long) r >> 31);
        }
        while (r - r % to + to - 1 < 0) {
            r = next(31);
        }
        return r % to;
    }

    @Override
    public long nextLong() {
        return ((long) next(32) << 32) + next(32);
    }

    @Override
    public boolean nextBoolean() {
        return next(1) != 0;
    }

    @Override
    public float nextFloat() {
        return next(24) * 0x1p-24f;
    }

    @Override
    public double nextDouble() {
        return (((long) next(26) << 27) + next(27)) * 0x1p-53;
    }

    @Override
    public void nextBytes(byte[] to) {
        int r = 0;
        for (int i = 0; i < to.length; i++) {
            r = i % 4 == 0 ? nextInt() : r >> 8;
            to[i] = (byte) r;
        }
    }

    /** The polar method of Marsaglia, which gives two numbers at once. */
    @Override
    public double nextGaussian() {
        if (hasSecond) {
            hasSecond = false;
            return second;
        }
        double a, b, s;
        do {
            a = 2 * nextDouble() - 1;
            b = 2 * nextDouble() - 1;
            s = a * a + b * b;
        } while (s >= 1 || s == 0);
        double far = Math.sqrt(-2 * Math.log(s) / s);
        second = b * far;
        hasSecond = true;
        return a * far;
    }
}
