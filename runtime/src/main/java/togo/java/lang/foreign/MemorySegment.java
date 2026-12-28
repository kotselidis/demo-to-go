package togo.java.lang.foreign;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.ArrayBufferView;
import togo.web.Js;

/** A piece of the browser's memory. */
public final class MemorySegment {

    private final JSObject view; // a DataView
    private final long size;
    private final boolean fixed;

    private MemorySegment(JSObject view, long size, boolean fixed) {
        this.view = view;
        this.size = size;
        this.fixed = fixed;
    }

    /** The memory of an array of JavaScript. */
    public static MemorySegment of(ArrayBufferView array) {
        return new MemorySegment(view(array), array.getByteLength(), false);
    }

    static MemorySegment room(long bytes) {
        return new MemorySegment(room(Math.toIntExact(bytes)), bytes, false);
    }

    @JSBody(params = "a", script = "return new DataView(a.buffer, a.byteOffset, a.byteLength);")
    private static native JSObject view(JSObject a);

    @JSBody(params = "bytes", script = "return new DataView(new ArrayBuffer(bytes));")
    private static native JSObject room(int bytes);

    @JSBody(params = {"v", "at", "size"}, script = "return new DataView(v.buffer, v.byteOffset + at, size);")
    private static native JSObject part(JSObject v, int at, int size);

    @JSBody(params = {"from", "at", "to", "there", "size"}, script = "new Uint8Array(to.buffer, to.byteOffset + there, size).set(new Uint8Array(from.buffer, from.byteOffset + at, size));")
    private static native void move(JSObject from, double at, JSObject to, double there, double size);

    @JSBody(params = {"v", "value"}, script = "new Int8Array(v.buffer, v.byteOffset, v.byteLength).fill(value);")
    private static native void fill(JSObject v, int value);

    public long byteSize() {
        return size;
    }

    public MemorySegment asReadOnly() {
        return new MemorySegment(view, size, true);
    }

    public boolean isReadOnly() {
        return fixed;
    }

    public MemorySegment asSlice(long at) {
        return asSlice(at, size - at);
    }

    public MemorySegment asSlice(long at, long bytes) {
        check(at, bytes);
        return new MemorySegment(part(view, (int) at, (int) bytes), bytes, fixed);
    }

    public MemorySegment fill(byte value) {
        write(0, 0);
        fill(view, value);
        return this;
    }

    public MemorySegment copyFrom(MemorySegment from) {
        copy(from, 0, this, 0, from.size);
        return this;
    }

    private void check(long at, long bytes) {
        if (at < 0 || bytes < 0 || at + bytes > size) {
            throw new IndexOutOfBoundsException("Out of bound access on segment: offset " + at + ", " + bytes + " bytes of " + size);
        }
    }

    private void write(long at, long bytes) {
        if (fixed) {
            throw new IllegalArgumentException("This segment is read-only");
        }
        check(at, bytes);
    }

    public static void copy(MemorySegment from, long at, MemorySegment to, long there, long bytes) {
        from.check(at, bytes);
        to.write(there, bytes);
        move(from.view, at, to.view, there, bytes);
    }

    public static void copy(MemorySegment from, ValueLayout kind, long at, MemorySegment to, ValueLayout other, long there, long count) {
        if (kind.byteSize() != other.byteSize() || kind.order() != other.order()) {
            throw new IllegalArgumentException("Copying between two layouts is not supported in the browser");
        }
        copy(from, at, to, there, count * kind.byteSize());
    }

    /** From memory to an array of Java. */
    public static void copy(MemorySegment from, ValueLayout kind, long at, Object array, int index, int count) {
        var to = heap(array, kind);
        copy(from, at, to, index * kind.byteSize(), count * kind.byteSize());
    }

    /** From an array of Java to memory. */
    public static void copy(Object array, int index, MemorySegment to, ValueLayout kind, long at, int count) {
        var from = heap(array, kind);
        copy(from, index * kind.byteSize(), to, at, count * kind.byteSize());
    }

    private static MemorySegment heap(Object array, ValueLayout kind) {
        if (kind.order() != ByteOrder.LITTLE_ENDIAN) {
            throw new IllegalArgumentException("Only little-endian numbers can be copied in the browser");
        }
        var all = switch (array) {
            case byte[] a -> ofArray(a);
            case short[] a -> ofArray(a);
            case char[] a -> ofArray(a);
            case int[] a -> ofArray(a);
            case long[] a -> ofArray(a);
            case float[] a -> ofArray(a);
            case double[] a -> ofArray(a);
            default -> throw new IllegalArgumentException("Not an array of numbers");
        };
        return all;
    }

    public byte[] asBytes() {
        return toArray(ValueLayout.JAVA_BYTE);
    }

    /** The same bytes, but as a copy: a ByteBuffer of the browser cannot look at other memory. */
    public ByteBuffer asByteBuffer() {
        return ByteBuffer.wrap(asBytes()).asReadOnlyBuffer();
    }

    public String getString(long at) {
        long end = at;
        while (get(ValueLayout.JAVA_BYTE, end) != 0) {
            end++;
        }
        return new String(asSlice(at, end - at).asBytes(), StandardCharsets.UTF_8);
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getInt8(at);")
    private static native byte getByte(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setInt8(at, value);")
    private static native void setByte(JSObject v, int at, byte value, boolean little);

    public byte get(ValueLayout.OfByte kind, long at) {
        check(at, 1);
        return getByte(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfByte kind, long at, byte value) {
        write(at, 1);
        setByte(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public byte getAtIndex(ValueLayout.OfByte kind, long index) {
        return get(kind, index * 1);
    }

    public void setAtIndex(ValueLayout.OfByte kind, long index, byte value) {
        set(kind, index * 1, value);
    }

    public byte[] toArray(ValueLayout.OfByte kind) {
        var all = new byte[Math.toIntExact(size / 1)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(byte[] array) {
        return of(Js.memory(array));
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getInt16(at, little);")
    private static native short getShort(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setInt16(at, value, little);")
    private static native void setShort(JSObject v, int at, short value, boolean little);

    public short get(ValueLayout.OfShort kind, long at) {
        check(at, 2);
        return getShort(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfShort kind, long at, short value) {
        write(at, 2);
        setShort(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public short getAtIndex(ValueLayout.OfShort kind, long index) {
        return get(kind, index * 2);
    }

    public void setAtIndex(ValueLayout.OfShort kind, long index, short value) {
        set(kind, index * 2, value);
    }

    public short[] toArray(ValueLayout.OfShort kind) {
        var all = new short[Math.toIntExact(size / 2)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(short[] array) {
        return of(Js.memory(array));
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getUint16(at, little);")
    private static native char getChar(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setUint16(at, value, little);")
    private static native void setChar(JSObject v, int at, char value, boolean little);

    public char get(ValueLayout.OfChar kind, long at) {
        check(at, 2);
        return getChar(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfChar kind, long at, char value) {
        write(at, 2);
        setChar(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public char getAtIndex(ValueLayout.OfChar kind, long index) {
        return get(kind, index * 2);
    }

    public void setAtIndex(ValueLayout.OfChar kind, long index, char value) {
        set(kind, index * 2, value);
    }

    public char[] toArray(ValueLayout.OfChar kind) {
        var all = new char[Math.toIntExact(size / 2)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(char[] array) {
        return of(Js.memory(array));
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getInt32(at, little);")
    private static native int getInt(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setInt32(at, value, little);")
    private static native void setInt(JSObject v, int at, int value, boolean little);

    public int get(ValueLayout.OfInt kind, long at) {
        check(at, 4);
        return getInt(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfInt kind, long at, int value) {
        write(at, 4);
        setInt(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public int getAtIndex(ValueLayout.OfInt kind, long index) {
        return get(kind, index * 4);
    }

    public void setAtIndex(ValueLayout.OfInt kind, long index, int value) {
        set(kind, index * 4, value);
    }

    public int[] toArray(ValueLayout.OfInt kind) {
        var all = new int[Math.toIntExact(size / 4)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(int[] array) {
        return of(Js.memory(array));
    }

    public long get(ValueLayout.OfLong kind, long at) {
        check(at, 8);
        boolean little = kind.order() == ByteOrder.LITTLE_ENDIAN;
        long a = getInt(view, (int) at, little) & 0xffffffffL, b = getInt(view, (int) at + 4, little) & 0xffffffffL;
        return little ? b << 32 | a : a << 32 | b;
    }

    public void set(ValueLayout.OfLong kind, long at, long value) {
        write(at, 8);
        boolean little = kind.order() == ByteOrder.LITTLE_ENDIAN;
        setInt(view, (int) at, (int) (little ? value : value >> 32), little);
        setInt(view, (int) at + 4, (int) (little ? value >> 32 : value), little);
    }

    public long getAtIndex(ValueLayout.OfLong kind, long index) {
        return get(kind, index * 8);
    }

    public void setAtIndex(ValueLayout.OfLong kind, long index, long value) {
        set(kind, index * 8, value);
    }

    public long[] toArray(ValueLayout.OfLong kind) {
        var all = new long[Math.toIntExact(size / 8)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(long[] array) {
        return of(Js.memory(array));
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getFloat32(at, little);")
    private static native float getFloat(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setFloat32(at, value, little);")
    private static native void setFloat(JSObject v, int at, float value, boolean little);

    public float get(ValueLayout.OfFloat kind, long at) {
        check(at, 4);
        return getFloat(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfFloat kind, long at, float value) {
        write(at, 4);
        setFloat(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public float getAtIndex(ValueLayout.OfFloat kind, long index) {
        return get(kind, index * 4);
    }

    public void setAtIndex(ValueLayout.OfFloat kind, long index, float value) {
        set(kind, index * 4, value);
    }

    public float[] toArray(ValueLayout.OfFloat kind) {
        var all = new float[Math.toIntExact(size / 4)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(float[] array) {
        return of(Js.memory(array));
    }

    @JSBody(params = {"v", "at", "little"}, script = "return v.getFloat64(at, little);")
    private static native double getDouble(JSObject v, int at, boolean little);

    @JSBody(params = {"v", "at", "value", "little"}, script = "v.setFloat64(at, value, little);")
    private static native void setDouble(JSObject v, int at, double value, boolean little);

    public double get(ValueLayout.OfDouble kind, long at) {
        check(at, 8);
        return getDouble(view, (int) at, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public void set(ValueLayout.OfDouble kind, long at, double value) {
        write(at, 8);
        setDouble(view, (int) at, value, kind.order() == ByteOrder.LITTLE_ENDIAN);
    }

    public double getAtIndex(ValueLayout.OfDouble kind, long index) {
        return get(kind, index * 8);
    }

    public void setAtIndex(ValueLayout.OfDouble kind, long index, double value) {
        set(kind, index * 8, value);
    }

    public double[] toArray(ValueLayout.OfDouble kind) {
        var all = new double[Math.toIntExact(size / 8)];
        copy(this, kind, 0, all, 0, all.length);
        return all;
    }

    public static MemorySegment ofArray(double[] array) {
        return of(Js.memory(array));
    }
}
