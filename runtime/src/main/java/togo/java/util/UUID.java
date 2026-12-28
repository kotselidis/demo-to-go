package togo.java.util;

import java.security.NoSuchAlgorithmException;
import org.teavm.jso.JSBody;
import togo.java.security.MessageDigest;

public final class UUID implements Comparable<UUID> {

    private final long high, low;

    public UUID(long high, long low) {
        this.high = high;
        this.low = low;
    }

    @JSBody(script = "return crypto.randomUUID();")
    private static native String random();

    public static UUID randomUUID() {
        return fromString(random());
    }

    public static UUID nameUUIDFromBytes(byte[] name) {
        byte[] sum;
        try {
            sum = MessageDigest.getInstance("MD5").digest(name);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        sum[6] = (byte) (sum[6] & 0x0f | 0x30);
        sum[8] = (byte) (sum[8] & 0x3f | 0x80);
        long high = 0, low = 0;
        for (int i = 0; i < 8; i++) {
            high = high << 8 | sum[i] & 255;
            low = low << 8 | sum[8 + i] & 255;
        }
        return new UUID(high, low);
    }

    public static UUID fromString(String text) {
        String[] p = text.split("-", -1);
        if (p.length != 5) {
            throw new IllegalArgumentException("Invalid UUID string: " + text);
        }
        return new UUID((Long.parseLong(p[0], 16) & 0xffffffffL) << 32 | (Long.parseLong(p[1], 16) & 0xffff) << 16 | Long.parseLong(p[2], 16) & 0xffff, (Long.parseLong(p[3], 16) & 0xffff) << 48 | Long.parseLong(p[4], 16) & 0xffffffffffffL);
    }

    public long getMostSignificantBits() {
        return high;
    }

    public long getLeastSignificantBits() {
        return low;
    }

    public int version() {
        return (int) (high >> 12 & 15);
    }

    @Override
    public String toString() {
        String h = HexFormat.of().toHexDigits(high), l = HexFormat.of().toHexDigits(low);
        return h.substring(0, 8) + "-" + h.substring(8, 12) + "-" + h.substring(12) + "-" + l.substring(0, 4) + "-" + l.substring(4);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof UUID u && u.high == high && u.low == low;
    }

    @Override
    public int hashCode() {
        long both = high ^ low;
        return (int) (both >> 32) ^ (int) both;
    }

    @Override
    public int compareTo(UUID o) {
        int c = Long.compare(high, o.high);
        return c != 0 ? c : Long.compare(low, o.low);
    }
}
