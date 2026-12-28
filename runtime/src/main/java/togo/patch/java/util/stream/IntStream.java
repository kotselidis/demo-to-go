package togo.patch.java.util.stream;

public final class IntStream {

    /** There is only one core. */
    public static java.util.stream.IntStream parallel(java.util.stream.IntStream all) {
        return all;
    }
}
