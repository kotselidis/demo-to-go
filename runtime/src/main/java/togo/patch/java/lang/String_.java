package togo.patch.java.lang;

import java.util.Locale;
import togo.web.Format;

/** Has another name than String, so that its neighbours can still say String. */
public final class String_ {

    public static String format(String text, Object... args) {
        return Format.format(null, text, args);
    }

    public static String format(Locale locale, String text, Object... args) {
        return Format.format(locale, text, args);
    }

    public static String formatted(String text, Object... args) {
        return Format.format(null, text, args);
    }
}
