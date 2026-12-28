package togo.patch.java.util.stream;

public final class LongStream {

    /** There is only one core. */
    public static java.util.stream.LongStream parallel(java.util.stream.LongStream all) {
        return all;
    }
}
