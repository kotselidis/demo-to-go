package io.vertx.core.buffer;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Bytes that can grow. */
public final class Buffer {

    private byte[] all;
    private int size;

    private Buffer(byte[] all, int size) {
        this.all = all;
        this.size = size;
    }

    public static Buffer buffer() {
        return buffer(64);
    }

    public static Buffer buffer(int expected) {
        return new Buffer(new byte[Math.max(16, expected)], 0);
    }

    public static Buffer buffer(byte[] bytes) {
        return new Buffer(bytes, bytes.length);
    }

    public static Buffer buffer(String text) {
        return buffer(text.getBytes(StandardCharsets.UTF_8));
    }

    public int length() {
        return size;
    }

    public byte[] getBytes() {
        return size == all.length ? all : Arrays.copyOf(all, size);
    }

    public byte[] getBytes(int from, int to) {
        check(from, to - from);
        return Arrays.copyOfRange(all, from, to);
    }

    private void check(int at, int bytes) {
        if (at < 0 || bytes < 0 || at + bytes > size) {
            throw new IndexOutOfBoundsException("index: " + at + ", length: " + bytes + " (expected: range(0, " + size + "))");
        }
    }

    private int room(int bytes) {
        int at = size;
        size += bytes;
        if (size > all.length) {
            all = Arrays.copyOf(all, Math.max(size, 2 * all.length));
        }
        return at;
    }

    public Buffer appendBytes(byte[] bytes) {
        return appendBytes(bytes, 0, bytes.length);
    }

    public Buffer appendBytes(byte[] bytes, int from, int count) {
        System.arraycopy(bytes, from, all(count), size - count, count);
        return this;
    }

    private byte[] all(int more) {
        room(more);
        return all;
    }

    public Buffer appendBuffer(Buffer other) {
        return appendBytes(other.getBytes());
    }

    public Buffer appendString(String text) {
        return appendBytes(text.getBytes(StandardCharsets.UTF_8));
    }

    private long read(int at, int bytes, boolean little) {
        check(at, bytes);
        long v = 0;
        for (int i = 0; i < bytes; i++) {
            v = v << 8 | all[little ? at + bytes - 1 - i : at + i] & 255;
        }
        return v;
    }

    private Buffer add(long v, int bytes, boolean little) {
        int at = room(bytes);
        for (int i = 0; i < bytes; i++) {
            all[little ? at + i : at + bytes - 1 - i] = (byte) (v >>> 8 * i);
        }
        return this;
    }

    public byte getByte(int at) {
        return (byte) read(at, 1, false);
    }

    public Buffer appendByte(byte v) {
        return add(v, 1, false);
    }

    public short getShort(int at) {
        return (short) read(at, 2, false);
    }

    public Buffer appendShort(short v) {
        return add(v, 2, false);
    }

    public int getInt(int at) {
        return (int) read(at, 4, false);
    }

    public Buffer appendInt(int v) {
        return add(v, 4, false);
    }

    public long getLong(int at) {
        return (long) read(at, 8, false);
    }

    public Buffer appendLong(long v) {
        return add(v, 8, false);
    }

    public float getFloat(int at) {
        return Float.intBitsToFloat(getInt(at));
    }

    public Buffer appendFloat(float v) {
        return appendInt(Float.floatToRawIntBits(v));
    }

    public double getDouble(int at) {
        return Double.longBitsToDouble(getLong(at));
    }

    public Buffer appendDouble(double v) {
        return appendLong(Double.doubleToRawLongBits(v));
    }

    public int getUnsignedShort(int at) {
        return getShort(at) & 0xffff;
    }

    public short getShortLE(int at) {
        return (short) read(at, 2, true);
    }

    public Buffer appendShortLE(short v) {
        return add(v, 2, true);
    }

    public int getIntLE(int at) {
        return (int) read(at, 4, true);
    }

    public Buffer appendIntLE(int v) {
        return add(v, 4, true);
    }

    public long getLongLE(int at) {
        return (long) read(at, 8, true);
    }

    public Buffer appendLongLE(long v) {
        return add(v, 8, true);
    }

    public float getFloatLE(int at) {
        return Float.intBitsToFloat(getIntLE(at));
    }

    public Buffer appendFloatLE(float v) {
        return appendIntLE(Float.floatToRawIntBits(v));
    }

    public double getDoubleLE(int at) {
        return Double.longBitsToDouble(getLongLE(at));
    }

    public Buffer appendDoubleLE(double v) {
        return appendLongLE(Double.doubleToRawLongBits(v));
    }

    public int getUnsignedShortLE(int at) {
        return getShortLE(at) & 0xffff;
    }

    public short getUnsignedByte(int at) {
        return (short) (getByte(at) & 255);
    }

    @Override
    public String toString() {
        return new String(all, 0, size, StandardCharsets.UTF_8);
    }
}
