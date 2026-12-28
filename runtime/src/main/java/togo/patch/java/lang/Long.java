package togo.patch.java.lang;

public final class Long {

    public static long parseUnsignedLong(String text, int radix) {
        return new java.math.BigInteger(text, radix).longValue();
    }

    public static long parseUnsignedLong(String text) {
        return parseUnsignedLong(text, 10);
    }
}
