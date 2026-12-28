package togo.patch.java.util.stream;

public final class DoubleStream {

    /** There is only one core. */
    public static java.util.stream.DoubleStream parallel(java.util.stream.DoubleStream all) {
        return all;
    }
}
