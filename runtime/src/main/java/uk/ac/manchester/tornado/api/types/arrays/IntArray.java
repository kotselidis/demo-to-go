package uk.ac.manchester.tornado.api.types.arrays;

import java.util.Arrays;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.Int32Array;
import togo.java.lang.foreign.MemorySegment;
import togo.web.Js;

/** Like TornadoVM's own, but the memory belongs to the browser, so that WebGPU can read it without a copy. */
public final class IntArray extends TornadoNativeArray {

    private final Int32Array data;
    private final int size;

    public IntArray(int size) {
        this(new Int32Array(size));
    }

    public IntArray(long size) {
        this(Math.toIntExact(size));
    }

    private IntArray(Int32Array data) {
        this.data = data;
        size = data.getLength();
    }

    public static IntArray fromArray(int[] values) {
        var array = new IntArray(values.length);
        for (int i = 0; i < values.length; i++) {
            array.data.set(i, values[i]);
        }
        return array;
    }

    public static IntArray fromElements(int... values) {
        return fromArray(values);
    }

    /** A copy. */
    public static IntArray fromSegment(MemorySegment segment) {
        var array = new IntArray(segment.byteSize() / 4);
        array.getSegment().copyFrom(segment);
        return array;
    }

    public void set(int at, int value) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        data.set(at, value);
    }

    public int get(int at) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        return data.get(at);
    }

    public void init(int value) {
        for (int i = 0; i < size; i++) {
            data.set(i, value);
        }
    }

    public void clear() {
        init(0);
    }

    public int[] toHeapArray() {
        var all = new int[size];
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
        return 4;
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
