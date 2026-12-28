package togo.patch.java.util.stream;

public final class Stream {

    /** There is only one core. */
    public static <T> java.util.stream.Stream<T> parallel(java.util.stream.Stream<T> all) {
        return all;
    }
}
