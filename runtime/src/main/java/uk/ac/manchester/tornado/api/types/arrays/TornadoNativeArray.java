package uk.ac.manchester.tornado.api.types.arrays;

import org.teavm.jso.typedarrays.ArrayBufferView;
import togo.java.lang.foreign.MemorySegment;

public abstract class TornadoNativeArray {

    public static final long ARRAY_HEADER = 0;

    public abstract int getSize();

    public abstract int getElementSize();

    /** For WebGPU. */
    public abstract ArrayBufferView memory();

    public MemorySegment getSegment() {
        return MemorySegment.of(memory());
    }

    public MemorySegment getSegmentWithHeader() {
        return getSegment();
    }

    public long getNumBytesOfSegment() {
        return (long) getSize() * getElementSize();
    }

    public long getNumBytesOfSegmentWithHeader() {
        return getNumBytesOfSegment();
    }

    static IndexOutOfBoundsException outside(int at, int size) {
        return new IndexOutOfBoundsException("Index " + at + " out of bounds for length " + size);
    }
}
