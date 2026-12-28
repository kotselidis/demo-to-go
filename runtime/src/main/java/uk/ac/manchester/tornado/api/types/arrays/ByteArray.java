package uk.ac.manchester.tornado.api.types.arrays;

import java.util.Arrays;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.Int8Array;
import togo.java.lang.foreign.MemorySegment;
import togo.web.Js;

/** Like TornadoVM's own, but the memory belongs to the browser, so that WebGPU can read it without a copy. */
public final class ByteArray extends TornadoNativeArray {

    private final Int8Array data;
    private final int size;

    public ByteArray(int size) {
        this(new Int8Array(size));
    }

    public ByteArray(long size) {
        this(Math.toIntExact(size));
    }

    private ByteArray(Int8Array data) {
        this.data = data;
        size = data.getLength();
    }

    public static ByteArray fromArray(byte[] values) {
        var array = new ByteArray(values.length);
        for (int i = 0; i < values.length; i++) {
            array.data.set(i, values[i]);
        }
        return array;
    }

    public static ByteArray fromElements(byte... values) {
        return fromArray(values);
    }

    /** A copy. */
    public static ByteArray fromSegment(MemorySegment segment) {
        var array = new ByteArray(segment.byteSize() / 1);
        array.getSegment().copyFrom(segment);
        return array;
    }

    public void set(int at, byte value) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        data.set(at, value);
    }

    public byte get(int at) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        return data.get(at);
    }

    public void init(byte value) {
        for (int i = 0; i < size; i++) {
            data.set(i, value);
        }
    }

    public void clear() {
        init((byte) 0);
    }

    public byte[] toHeapArray() {
        var all = new byte[size];
        for (int i = 0; i < size; i++) {
            all[i] = data.get(i);
        }
        return all;
    }

    @Override
    public int getSize() {
        return size;
    }

    @Override
    public int getElementSize() {
        return 1;
    }

    @Override
    public ArrayBufferView memory() {
        return data;
    }

    @Override
    public String toString() {
        return Arrays.toString(toHeapArray());
    }
}
