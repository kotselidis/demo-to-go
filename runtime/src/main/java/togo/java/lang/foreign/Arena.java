package togo.java.lang.foreign;

/** The browser gives memory back by itself, so an arena only hands it out. */
public final class Arena implements AutoCloseable {

    private static final Arena ONE = new Arena();

    private Arena() {
    }

    public static Arena ofConfined() {
        return ONE;
    }

    public static Arena ofShared() {
        return ONE;
    }

    public static Arena ofAuto() {
        return ONE;
    }

    public static Arena global() {
        return ONE;
    }

    public MemorySegment allocate(long bytes) {
        return MemorySegment.room(bytes);
    }

    public MemorySegment allocate(long bytes, long together) {
        return MemorySegment.room(bytes);
    }

    public MemorySegment allocate(ValueLayout kind) {
        return allocate(kind.byteSize());
    }

    public MemorySegment allocate(ValueLayout kind, long count) {
        return allocate(kind.byteSize() * count);
    }

    public MemorySegment allocateFrom(ValueLayout.OfByte kind, byte... values) {
        return allocate(values.length * 1L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfShort kind, short... values) {
        return allocate(values.length * 2L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfChar kind, char... values) {
        return allocate(values.length * 2L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfInt kind, int... values) {
        return allocate(values.length * 4L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfLong kind, long... values) {
        return allocate(values.length * 8L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfFloat kind, float... values) {
        return allocate(values.length * 4L).copyFrom(MemorySegment.ofArray(values));
    }

    public MemorySegment allocateFrom(ValueLayout.OfDouble kind, double... values) {
        return allocate(values.length * 8L).copyFrom(MemorySegment.ofArray(values));
    }

    @Override
    public void close() {
    }
}
