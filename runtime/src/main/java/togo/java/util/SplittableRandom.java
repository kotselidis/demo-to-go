package togo.java.util;

import togo.java.util.random.RandomGenerator;

/** SplitMix, from "Fast splittable pseudorandom number generators" by Steele, Lea and Flood. */
public final class SplittableRandom implements RandomGenerator {

    private static final long GOLDEN = 0x9e3779b97f4a7c15L;

    private long seed;
    private final long step;

    public SplittableRandom() {
        this(new Random().nextLong());
    }

    public SplittableRandom(long seed) {
        this(seed, GOLDEN);
    }

    private SplittableRandom(long seed, long step) {
        this.seed = seed;
        this.step = step;
    }

    private long next() {
        return seed += step;
    }

    @Override
    public long nextLong() {
        long z = next();
        z = (z ^ z >>> 30) * 0xbf58476d1ce4e5b9L;
        z = (z ^ z >>> 27) * 0x94d049bb133111ebL;
        return z ^ z >>> 31;
    }

    @Override
    public int nextInt() {
        long z = next();
        z = (z ^ z >>> 33) * 0x62a9d9ed799705f5L;
        return (int) ((z ^ z >>> 28) * 0xcb24d0a5c88c35b3L >>> 32);
    }

    public SplittableRandom split() {
        long first = nextLong(), z = next();
        z = (z ^ z >>> 33) * 0xff51afd7ed558ccdL;
        z = (z ^ z >>> 33) * 0xc4ceb9fe1a85ec53L;
        z = z ^ z >>> 33 | 1;
        return new SplittableRandom(first, Long.bitCount(z ^ z >>> 1) < 24 ? z ^ 0xaaaaaaaaaaaaaaaaL : z);
    }
}
