package togo.java.util.random;

import togo.java.util.Random;
import togo.java.util.SplittableRandom;

/** Knows L64X128MixRandom, SplittableRandom and Random. */
public final class RandomGeneratorFactory<T extends RandomGenerator> {

    private final String name;

    private RandomGeneratorFactory(String name) {
        this.name = name;
    }

    public static <T extends RandomGenerator> RandomGeneratorFactory<T> of(String name) {
        if (!name.equals("L64X128MixRandom") && !name.equals("Random") && !name.equals("SplittableRandom")) {
            throw new IllegalArgumentException("No implementation of the random number generator algorithm \"" + name + "\" is available in the browser");
        }
        return new RandomGeneratorFactory<>(name);
    }

    public static RandomGeneratorFactory<RandomGenerator> getDefault() {
        return of("L64X128MixRandom");
    }

    public String name() {
        return name;
    }

    public T create() {
        return create(new Random().nextLong());
    }

    @SuppressWarnings("unchecked")
    public T create(long seed) {
        return (T) switch (name) {
            case "Random" -> new Random(seed);
            case "SplittableRandom" -> new SplittableRandom(seed);
            default -> new L64X128(seed);
        };
    }

    /** L64X128MixRandom, from "LXM: better splittable pseudorandom number generators" by Steele and Vigna. */
    private static final class L64X128 implements RandomGenerator {

        private static final long M = 0xd1342543de82ef95L, GOLDEN = 0x9e3779b97f4a7c15L, SILVER = 0x6a09e667f3bcc909L;
        private final long a;
        private long s, x0, x1;

        L64X128(long seed) {
            seed ^= SILVER;
            a = murmur(seed) | 1;
            s = 1;
            x0 = stafford(seed);
            x1 = stafford(seed + GOLDEN);
            if ((x0 | x1) == 0) {
                x0 = stafford(seed + 2 * GOLDEN);
                x1 = stafford(seed + 3 * GOLDEN);
            }
        }

        private static long murmur(long z) {
            z = (z ^ z >>> 33) * 0xff51afd7ed558ccdL;
            z = (z ^ z >>> 33) * 0xc4ceb9fe1a85ec53L;
            return z ^ z >>> 33;
        }

        private static long stafford(long z) {
            z = (z ^ z >>> 30) * 0xbf58476d1ce4e5b9L;
            z = (z ^ z >>> 27) * 0x94d049bb133111ebL;
            return z ^ z >>> 31;
        }

        private static long lea(long z) {
            z = (z ^ z >>> 32) * 0xdaba0b6eb09322e3L;
            z = (z ^ z >>> 32) * 0xdaba0b6eb09322e3L;
            return z ^ z >>> 32;
        }

        @Override
        public long nextLong() {
            long result = lea(s + x0);
            s = M * s + a;
            long q0 = x0, q1 = x1;
            q1 ^= q0;
            q0 = Long.rotateLeft(q0, 24);
            q0 = q0 ^ q1 ^ q1 << 16;
            q1 = Long.rotateLeft(q1, 37);
            x0 = q0;
            x1 = q1;
            return result;
        }
    }
}
