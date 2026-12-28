package togo.patch.java.util.regex;

import java.util.stream.Stream;

public final class Pattern {

    public static Stream<String> splitAsStream(java.util.regex.Pattern p, CharSequence text) {
        return Stream.of(p.split(text));
    }
}
