package togo.java.util.random;

import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/** The same seed gives the same numbers as Java's, except for nextGaussian and nextExponential: those are as likely, but others. */
public interface RandomGenerator {

    long nextLong();

    static RandomGenerator of(String name) {
        return RandomGeneratorFactory.of(name).create();
    }

    static RandomGenerator getDefault() {
        return RandomGeneratorFactory.getDefault().create();
    }

    private static void check(boolean fine) {
        if (!fine) {
            throw new IllegalArgumentException("bound must be greater than origin");
        }
    }

    default int nextInt() {
        return (int) (nextLong() >>> 32);
    }

    default boolean nextBoolean() {
        return nextInt() < 0;
    }

    default float nextFloat() {
        return (nextInt() >>> 8) * 0x1p-24f;
    }

    default double nextDouble() {
        return (nextLong() >>> 11) * 0x1p-53;
    }

    default int nextInt(int to) {
        check(to > 0);
        return fairInt(to);
    }

    /** Numbers from 0 on. What would make small ones more likely is thrown away. */
    private int fairInt(int count) {
        int r = nextInt();
        if ((count & count - 1) == 0) {
            return r & count - 1;
        }
        while (true) {
            int u = r >>> 1, rest = u % count;
            if (u - rest + count - 1 >= 0) {
                return rest;
            }
            r = nextInt();
        }
    }

    default int nextInt(int from, int to) {
        check(from < to);
        if (to - from > 0) {
            return from + fairInt(to - from);
        }
        while (true) { // the range is larger than the largest number
            int r = nextInt();
            if (r >= from && r < to) {
                return r;
            }
        }
    }

    default long nextLong(long to) {
        check(to > 0);
        return fairLong(to);
    }

    /** Numbers from 0 on. What would make small ones more likely is thrown away. */
    private long fairLong(long count) {
        long r = nextLong();
        if ((count & count - 1) == 0) {
            return r & count - 1;
        }
        while (true) {
            long u = r >>> 1, rest = u % count;
            if (u - rest + count - 1 >= 0) {
                return rest;
            }
            r = nextLong();
        }
    }

    default long nextLong(long from, long to) {
        check(from < to);
        if (to - from > 0) {
            return from + fairLong(to - from);
        }
        while (true) { // the range is larger than the largest number
            long r = nextLong();
            if (r >= from && r < to) {
                return r;
            }
        }
    }

    default float nextFloat(float to) {
        check(to > 0 && to < Float.POSITIVE_INFINITY);
        float r = nextFloat() * to;
        return r >= to ? Math.nextDown(to) : r;
    }

    default float nextFloat(float from, float to) {
        check(from < to && to - from < Float.POSITIVE_INFINITY);
        float r = nextFloat() * (to - from) + from;
        return r >= to ? Math.nextDown(to) : r;
    }

    default double nextDouble(double to) {
        check(to > 0 && to < Double.POSITIVE_INFINITY);
        double r = nextDouble() * to;
        return r >= to ? Math.nextDown(to) : r;
    }

    default double nextDouble(double from, double to) {
        check(from < to && to - from < Double.POSITIVE_INFINITY);
        double r = nextDouble() * (to - from) + from;
        return r >= to ? Math.nextDown(to) : r;
    }

    default void nextBytes(byte[] to) {
        long r = 0;
        for (int i = 0; i < to.length; i++) {
            r = i % 8 == 0 ? nextLong() : r >> 8;
            to[i] = (byte) r;
        }
    }

    default double nextGaussian() {
        return Math.sqrt(-2 * Math.log(1 - nextDouble())) * Math.cos(2 * Math.PI * nextDouble());
    }

    default double nextGaussian(double middle, double wide) {
        if (wide < 0) {
            throw new IllegalArgumentException("standard deviation must be non-negative");
        }
        return middle + wide * nextGaussian();
    }

    default double nextExponential() {
        return -Math.log(1 - nextDouble());
    }

    default IntStream ints() {
        return IntStream.generate(this::nextInt);
    }

    default IntStream ints(long count) {
        return ints().limit(count);
    }

    default IntStream ints(int from, int to) {
        check(from < to);
        return IntStream.generate(() -> nextInt(from, to));
    }

    default IntStream ints(long count, int from, int to) {
        return ints(from, to).limit(count);
    }

    default LongStream longs() {
        return LongStream.generate(this::nextLong);
    }

    default LongStream longs(long count) {
        return longs().limit(count);
    }

    default LongStream longs(long from, long to) {
        check(from < to);
        return LongStream.generate(() -> nextLong(from, to));
    }

    default LongStream longs(long count, long from, long to) {
        return longs(from, to).limit(count);
    }

    default DoubleStream doubles() {
        return DoubleStream.generate(this::nextDouble);
    }

    default DoubleStream doubles(long count) {
        return doubles().limit(count);
    }

    default DoubleStream doubles(double from, double to) {
        check(from < to);
        return DoubleStream.generate(() -> nextDouble(from, to));
    }

    default DoubleStream doubles(long count, double from, double to) {
        return doubles(from, to).limit(count);
    }
}
