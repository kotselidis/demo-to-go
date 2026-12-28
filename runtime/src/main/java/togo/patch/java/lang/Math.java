package togo.patch.java.lang;

public final class Math {

    public static long multiplyHigh(long a, long b) {
        long a1 = a >> 32, a0 = a & 0xffffffffL, b1 = b >> 32, b0 = b & 0xffffffffL, t = a1 * b0 + (a0 * b0 >>> 32);
        return a1 * b1 + (t >> 32) + ((t & 0xffffffffL) + a0 * b1 >> 32);
    }

    /** TeaVM's own one is wrong for large numbers. */
    public static double IEEEremainder(double a, double b) {
        if (Double.isNaN(a) || Double.isNaN(b) || Double.isInfinite(a) || b == 0) {
            return Double.NaN;
        }
        if (Double.isInfinite(b)) {
            return a;
        }
        double y = java.lang.Math.abs(b), x = java.lang.Math.abs(a);
        if (y <= Double.MAX_VALUE / 2) {
            x %= 2 * y;
        }
        if (y < 2 * Double.MIN_NORMAL) {
            if (x + x > y) {
                x -= y;
                if (x + x >= y) {
                    x -= y;
                }
            }
        } else if (x > 0.5 * y) {
            x -= y;
            if (x >= 0.5 * y) {
                x -= y;
            }
        }
        return java.lang.Math.copySign(1, a) < 0 ? -x : x;
    }
}
