package togo.java.security;

import java.security.NoSuchAlgorithmException;

/** Checksums. SHA-256 and MD5 are here, others are not. */
public abstract class MessageDigest {

    private final String name;

    protected MessageDigest(String name) {
        this.name = name;
    }

    public static MessageDigest getInstance(String name) throws NoSuchAlgorithmException {
        return switch (name.toUpperCase()) {
            case "SHA-256" -> new Sha256();
            case "MD5" -> new Md5();
            default -> throw new NoSuchAlgorithmException(name + " MessageDigest not available in the browser");
        };
    }

    public final String getAlgorithm() {
        return name;
    }

    public void update(byte one) {
        update(new byte[] {one}, 0, 1);
    }

    public void update(byte[] all) {
        update(all, 0, all.length);
    }

    public abstract void update(byte[] from, int at, int size);

    public abstract byte[] digest();

    public byte[] digest(byte[] all) {
        update(all);
        return digest();
    }

    public abstract void reset();

    public static boolean isEqual(byte[] a, byte[] b) {
        return java.util.Arrays.equals(a, b);
    }

    /** Both work in blocks of 64 bytes, and end with the length. */
    private abstract static class Blocks extends MessageDigest {

        private final byte[] block = new byte[64];
        private final boolean big;
        private long length;
        int[] state;

        Blocks(String name, boolean big) {
            super(name);
            this.big = big;
            reset();
        }

        abstract int[] start();

        abstract void mix(byte[] from, int at);

        @Override
        public void reset() {
            length = 0;
            state = start();
        }

        @Override
        public void update(byte[] from, int at, int size) {
            int here = (int) (length & 63);
            length += size;
            if (here > 0) {
                int fits = Math.min(64 - here, size);
                System.arraycopy(from, at, block, here, fits);
                at += fits;
                size -= fits;
                if (here + fits < 64) {
                    return;
                }
                mix(block, 0);
            }
            for (; size >= 64; at += 64, size -= 64) {
                mix(from, at);
            }
            System.arraycopy(from, at, block, 0, size);
        }

        @Override
        public byte[] digest() {
            long bits = length * 8;
            update((byte) 0x80);
            while ((length & 63) != 56) {
                update((byte) 0);
            }
            var end = new byte[8];
            for (int i = 0; i < 8; i++) {
                end[i] = (byte) (bits >>> 8 * (big ? 7 - i : i));
            }
            update(end);
            var out = new byte[state.length * 4];
            for (int i = 0; i < out.length; i++) {
                out[i] = (byte) (state[i / 4] >>> 8 * (big ? 3 - i % 4 : i % 4));
            }
            reset();
            return out;
        }
    }

    private static final class Sha256 extends Blocks {

        private static final int[] K = new int[64], H = new int[8];

        static { // the first bits behind the point of the roots of the first primes
            for (int n = 2, i = 0; i < 64; n++) {
                boolean prime = true;
                for (int d = 2; d * d <= n; d++) {
                    prime &= n % d != 0;
                }
                if (prime) {
                    if (i < 8) {
                        H[i] = (int) (long) ((Math.sqrt(n) % 1) * 4294967296.0);
                    }
                    K[i++] = (int) (long) ((Math.cbrt(n) % 1) * 4294967296.0);
                }
            }
        }

        private int[] w;

        Sha256() {
            super("SHA-256", true);
        }

        @Override
        int[] start() {
            return H.clone();
        }

        @Override
        void mix(byte[] from, int at) {
            if (w == null) {
                w = new int[64];
            }
            for (int i = 0; i < 16; i++) {
                w[i] = from[at + 4 * i] << 24 | (from[at + 4 * i + 1] & 255) << 16 | (from[at + 4 * i + 2] & 255) << 8 | from[at + 4 * i + 3] & 255;
            }
            for (int i = 16; i < 64; i++) {
                int x = w[i - 15], y = w[i - 2];
                w[i] = w[i - 16] + w[i - 7] + (Integer.rotateRight(x, 7) ^ Integer.rotateRight(x, 18) ^ x >>> 3) + (Integer.rotateRight(y, 17) ^ Integer.rotateRight(y, 19) ^ y >>> 10);
            }
            int a = state[0], b = state[1], c = state[2], d = state[3], e = state[4], f = state[5], g = state[6], h = state[7];
            for (int i = 0; i < 64; i++) {
                int one = h + (Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25)) + (e & f ^ ~e & g) + K[i] + w[i];
                int two = (Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22)) + (a & b ^ a & c ^ b & c);
                h = g;
                g = f;
                f = e;
                e = d + one;
                d = c;
                c = b;
                b = a;
                a = one + two;
            }
            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
            state[4] += e;
            state[5] += f;
            state[6] += g;
            state[7] += h;
        }
    }

    private static final class Md5 extends Blocks {

        private static final int[] TURN = {7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21}, K = new int[64];

        static {
            for (int i = 0; i < 64; i++) {
                K[i] = (int) (long) (Math.abs(Math.sin(i + 1)) * 4294967296.0);
            }
        }

        Md5() {
            super("MD5", false);
        }

        @Override
        int[] start() {
            return new int[] {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476};
        }

        @Override
        void mix(byte[] from, int at) {
            int a = state[0], b = state[1], c = state[2], d = state[3];
            for (int i = 0; i < 64; i++) {
                int f, g;
                switch (i >> 4) {
                    case 0 -> {
                        f = b & c | ~b & d;
                        g = i;
                    }
                    case 1 -> {
                        f = d & b | ~d & c;
                        g = 5 * i + 1 & 15;
                    }
                    case 2 -> {
                        f = b ^ c ^ d;
                        g = 3 * i + 5 & 15;
                    }
                    default -> {
                        f = c ^ (b | ~d);
                        g = 7 * i & 15;
                    }
                }
                int p = at + 4 * g, m = from[p] & 255 | (from[p + 1] & 255) << 8 | (from[p + 2] & 255) << 16 | from[p + 3] << 24;
                int next = b + Integer.rotateLeft(a + f + K[i] + m, TURN[(i >> 4) * 4 + (i & 3)]);
                a = d;
                d = c;
                c = b;
                b = next;
            }
            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
        }
    }
}
