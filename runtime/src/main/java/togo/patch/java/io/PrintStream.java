package togo.patch.java.io;

import java.util.Locale;
import togo.web.Format;

public final class PrintStream {

    public static java.io.PrintStream printf(java.io.PrintStream out, String text, Object... args) {
        return format(out, null, text, args);
    }

    public static java.io.PrintStream printf(java.io.PrintStream out, Locale locale, String text, Object... args) {
        return format(out, locale, text, args);
    }

    public static java.io.PrintStream format(java.io.PrintStream out, String text, Object... args) {
        return format(out, null, text, args);
    }

    public static java.io.PrintStream format(java.io.PrintStream out, Locale locale, String text, Object... args) {
        out.print(Format.format(locale, text, args));
        return out;
    }
}
