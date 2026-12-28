package uk.ac.manchester.tornado.api.types.arrays;

import java.util.Arrays;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.Float32Array;
import togo.java.lang.foreign.MemorySegment;
import togo.web.Js;

/** Like TornadoVM's own, but the memory belongs to the browser, so that WebGPU can read it without a copy. */
public final class FloatArray extends TornadoNativeArray {

    private final Float32Array data;
    private final int size;

    public FloatArray(int size) {
        this(new Float32Array(size));
    }

    public FloatArray(long size) {
        this(Math.toIntExact(size));
    }

    private FloatArray(Float32Array data) {
        this.data = data;
        size = data.getLength();
    }

    public static FloatArray fromArray(float[] values) {
        var array = new FloatArray(values.length);
        for (int i = 0; i < values.length; i++) {
            array.data.set(i, values[i]);
        }
        return array;
    }

    public static FloatArray fromElements(float... values) {
        return fromArray(values);
    }

    /** A copy. */
    public static FloatArray fromSegment(MemorySegment segment) {
        var array = new FloatArray(segment.byteSize() / 4);
        array.getSegment().copyFrom(segment);
        return array;
    }

    public void set(int at, float value) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        data.set(at, value);
    }

    public float get(int at) {
        if (at < 0 || at >= size) {
            throw outside(at, size);
        }
        return data.get(at);
    }

    public void init(float value) {
        for (int i = 0; i < size; i++) {
            data.set(i, value);
        }
    }

    public void clear() {
        init(0f);
    }

    public float[] toHeapArray() {
        var all = new float[size];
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
