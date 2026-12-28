package uk.ac.manchester.tornado.api.types.arrays;

import java.util.Arrays;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.Int16Array;
import togo.java.lang.foreign.MemorySegment;
import togo.web.Js;

/** Like TornadoVM's own, but the memory belongs to the browser, so that WebGPU can read it without a copy. */
public final class ShortArray extends TornadoNativeArray {

    private final Int16Array data;
    private final int size;

    public ShortArray(int size) {
        this(new Int16Array(size));
    }

    public ShortArray(long size) {
        this(Math.toIntExact(size));
    }

    private ShortArray(Int16Array data) {
        this.data = data;
        size = data.getLength();
    }

    public static ShortArray fromArray(short[] values) {
        var array = new ShortArray(values.length);
        for (int i = 0; i < values.length; i++) {
            array.data.set(i, values[i]);
        }
        return array;
    }

    public static ShortArray fromElements(short... values) {
        return fromArray(values);
    }

    /** A copy. */
    public static ShortArray fromSegment(MemorySegment segment) {
        var array = new ShortArray(segment.byteSize() / 2);
        array.getSegment().copyFrom(segment);
        return array;
    }

    public void set(int at, short value) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        data.set(at, value);
    }

    public short get(int at) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        return data.get(at);
    }

    public void init(short value) {
        for (int i = 0; i < size; i++) {
            data.set(i, value);
        }
    }

    public void clear() {
        init((short) 0);
    }

    public short[] toHeapArray() {
        var all = new short[size];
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
        return 2;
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
