package togo.patch.java.util.regex;

import java.util.ArrayList;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.stream.Stream;

public final class Matcher {

    public static Stream<MatchResult> results(java.util.regex.Matcher m) {
        var all = new ArrayList<MatchResult>();
        for (m.reset(); m.find();) {
            all.add(m.toMatchResult());
        }
        return all.stream();
    }

    public static String replaceAll(java.util.regex.Matcher m, Function<MatchResult, String> what) {
        return replace(m, what, Integer.MAX_VALUE);
    }

    public static String replaceFirst(java.util.regex.Matcher m, Function<MatchResult, String> what) {
        return replace(m, what, 1);
    }

    private static String replace(java.util.regex.Matcher m, Function<MatchResult, String> what, int most) {
        var out = new StringBuffer();
        m.reset();
        for (int n = 0; n < most && m.find(); n++) {
            m.appendReplacement(out, what.apply(m.toMatchResult()));
        }
        m.appendTail(out);
        return out.toString();
    }
}
