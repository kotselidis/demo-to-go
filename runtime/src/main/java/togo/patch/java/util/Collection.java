package togo.patch.java.util;

import java.util.stream.Stream;

public final class Collection {

    public static <T> Stream<T> parallelStream(java.util.Collection<T> all) {
        return all.stream();
    }
}
