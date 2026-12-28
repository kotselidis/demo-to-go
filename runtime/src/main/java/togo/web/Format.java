package togo.web;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.IllegalFormatConversionException;
import java.util.Locale;
import java.util.MissingFormatArgumentException;
import java.util.Objects;
import java.util.UnknownFormatConversionException;

/** What String.format does, rounded as in Java. TeaVM's own rounds other numbers up, and has no %e. */
public final class Format {

    private Format() {
    }

    public static String format(Locale locale, String text, Object... args) {
        if (locale != null && !locale.getLanguage().isEmpty() && !locale.getLanguage().equals("en")) {
            throw NotInBrowser.because("String.format", "numbers can be written only as in English, not for " + locale);
        }
        var out = new StringBuilder();
        int next = 0, last = -1;
        for (int i = 0; i < text.length();) {
            char c = text.charAt(i++);
            if (c != '%') {
                out.append(c);
                continue;
            }
            int start = i, digits = i;
            while (digits < text.length() && Character.isDigit(text.charAt(digits))) {
                digits++;
            }
            int index = -1;
            if (digits > i && digits < text.length() && text.charAt(digits) == '$') {
                index = Integer.parseInt(text.substring(i, digits)) - 1;
                i = digits + 1;
            }
            int flags = i;
            while (i < text.length() && "-#+ 0,(<".indexOf(text.charAt(i)) >= 0) {
                i++;
            }
            String flag = text.substring(flags, i);
            int from = i;
            while (i < text.length() && Character.isDigit(text.charAt(i))) {
                i++;
            }
            int width = i > from ? Integer.parseInt(text.substring(from, i)) : 0, precision = -1;
            if (i < text.length() && text.charAt(i) == '.') {
                from = ++i;
                while (i < text.length() && Character.isDigit(text.charAt(i))) {
                    i++;
                }
                if (i == from) {
                    throw new UnknownFormatConversionException("%");
                }
                precision = Integer.parseInt(text.substring(from, i));
            }
            if (i >= text.length()) {
                throw new UnknownFormatConversionException("%");
            }
            char kind = text.charAt(i++);
            if (kind == 'n') {
                out.append('\n');
                continue;
            }
            if (kind == '%') {
                pad(out, "%", width, flag);
                continue;
            }
            if ("bBhHsScCdoxXeEfgG".indexOf(kind) < 0) {
                throw new UnknownFormatConversionException(String.valueOf(kind));
            }
            int which = flag.contains("<") ? last : index >= 0 ? index : next++;
            if (which < 0 || which >= (args == null ? 1 : args.length)) {
                throw new MissingFormatArgumentException("%" + text.substring(start, i));
            }
            last = which;
            String made = one(kind, flag, width, precision, args == null ? null : args[which]);
            pad(out, Character.isUpperCase(kind) ? made.toUpperCase(Locale.ROOT) : made, width, flag);
        }
        return out.toString();
    }

    private static void pad(StringBuilder out, String text, int width, String flag) {
        String gap = " ".repeat(Math.max(0, width - text.length()));
        out.append(flag.contains("-") ? text + gap : gap + text);
    }

    private static String one(char kind, String flag, int width, int precision, Object o) {
        char k = Character.toLowerCase(kind);
        if (k == 'b' || k == 's' || k == 'h' || o == null) {
            String s = k == 'b' ? Boolean.toString(o instanceof Boolean b ? b : o != null) : k == 'h' && o != null ? Integer.toHexString(o.hashCode()) : Objects.toString(o);
            return precision >= 0 && precision < s.length() ? s.substring(0, precision) : s;
        }
        if (k == 'c') {
            return switch (o) {
                case Character c -> c.toString();
                case Integer i -> new String(Character.toChars(i));
                case Short s -> String.valueOf((char) s.shortValue());
                case Byte b -> String.valueOf((char) b.byteValue());
                default -> throw wrong(kind, o);
            };
        }
        if (k == 'd' || k == 'x' || k == 'o') {
            return whole(kind, k, flag, width, o);
        }
        if (o instanceof Float || o instanceof Double) {
            double v = ((Number) o).doubleValue();
            if (v != v || Double.isInfinite(v)) {
                String name = v != v ? "NaN" : "Infinity";
                return v < 0 ? flag.contains("(") ? "(" + name + ")" : "-" + name : v == v && flag.contains("+") ? "+" + name : name;
            }
            return real(k, flag, width, precision, Double.compare(v, 0) < 0, Double.toString(Math.abs(v)));
        }
        if (o instanceof BigDecimal b) {
            return real(k, flag, width, precision, b.signum() < 0, b.abs().toPlainString());
        }
        throw wrong(kind, o);
    }

    private static IllegalFormatConversionException wrong(char kind, Object o) {
        return new IllegalFormatConversionException(kind, o.getClass());
    }

    private static String whole(char kind, char k, String flag, int width, Object o) {
        int radix = k == 'x' ? 16 : 8;
        if (o instanceof BigInteger b) {
            String s = b.abs().toString(k == 'd' ? 10 : radix);
            return sign(k == 'd' ? commas(s, flag) : s, b.signum() < 0, flag, width);
        }
        if (!(o instanceof Integer || o instanceof Long || o instanceof Short || o instanceof Byte)) {
            throw wrong(kind, o);
        }
        long v = ((Number) o).longValue();
        if (k == 'd') {
            String s = Long.toString(v);
            return sign(commas(v < 0 ? s.substring(1) : s, flag), v < 0, flag, width);
        }
        if (!(o instanceof Long)) {
            v &= o instanceof Integer ? 0xffffffffL : o instanceof Short ? 0xffff : 0xff;
        }
        String s = k == 'x' ? Long.toHexString(v) : Long.toOctalString(v), before = flag.contains("#") ? k == 'x' ? "0x" : "0" : "";
        return before + (flag.contains("0") ? "0".repeat(Math.max(0, width - s.length() - before.length())) : "") + s;
    }

    /** @param number not negative, as Double.toString writes it */
    private static String real(char k, String flag, int width, int precision, boolean negative, String number) {
        int e = number.indexOf('E'), power = e < 0 ? 0 : Integer.parseInt(number.substring(e + 1));
        String m = e < 0 ? number : number.substring(0, e);
        int dot = m.indexOf('.');
        String digits = dot < 0 ? m : m.substring(0, dot) + m.substring(dot + 1);
        int point = (dot < 0 ? m.length() : dot) + power, zeros = 0; // the number is 0.digits, times ten to the power of point
        while (zeros < digits.length() && digits.charAt(zeros) == '0') {
            zeros++;
        }
        digits = digits.substring(zeros);
        point = digits.isEmpty() ? 1 : point - zeros;
        int behind = precision < 0 ? 6 : precision;
        if (k == 'g') {
            int count = Math.max(behind, 1);
            String[] r = round(digits, point, count);
            int size = digits.isEmpty() ? 1 : Integer.parseInt(r[1]);
            if (digits.isEmpty() || size > -4 && size <= count) {
                k = 'f';
                behind = Math.max(0, count - (digits.isEmpty() ? 1 : size));
            } else {
                k = 'e';
                behind = count - 1;
            }
        }
        String[] r = round(digits, point, k == 'e' ? behind + 1 : point + behind);
        String d = r[0];
        int at = Integer.parseInt(r[1]);
        if (k == 'e') {
            d = d.length() > behind + 1 ? d.substring(0, behind + 1) : d + "0".repeat(behind + 1 - d.length()); // 9.99 can become 10.0
            int p = digits.isEmpty() ? 0 : at - 1;
            String s = d.charAt(0) + (behind > 0 ? "." + d.substring(1) : flag.contains("#") ? "." : "") + "e" + (p < 0 ? "-" : "+") + (Math.abs(p) < 10 ? "0" : "") + Math.abs(p);
            return sign(s, negative, flag, width);
        }
        if (at <= 0) {
            d = "0".repeat(1 - at) + d;
            at = 1;
        }
        d += "0".repeat(Math.max(0, at + behind - d.length()));
        return sign(commas(d.substring(0, at), flag) + (behind > 0 ? "." + d.substring(at, at + behind) : flag.contains("#") ? "." : ""), negative, flag, width);
    }

    /** Keeps so many digits. A 5 goes up, as Java wants it. @return the digits, and where the point is */
    private static String[] round(String digits, int point, int count) {
        if (count >= digits.length()) {
            return new String[] {digits, "" + point};
        }
        if (count < 0) {
            return new String[] {"", "" + point};
        }
        boolean up = digits.charAt(count) >= '5';
        var d = new StringBuilder(digits.substring(0, count));
        for (int i = count - 1; up && i >= 0; i--) {
            up = d.charAt(i) == '9';
            d.setCharAt(i, up ? '0' : (char) (d.charAt(i) + 1));
        }
        if (up) {
            d.insert(0, '1');
            point++;
        }
        return new String[] {d.toString(), "" + point};
    }

    private static String commas(String s, String flag) {
        if (!flag.contains(",")) {
            return s;
        }
        var out = new StringBuilder(s);
        for (int i = s.length() - 3; i > 0; i -= 3) {
            out.insert(i, ',');
        }
        return out.toString();
    }

    private static String sign(String s, boolean negative, String flag, int width) {
        boolean around = negative && flag.contains("(");
        String before = around ? "(" : negative ? "-" : flag.contains("+") ? "+" : flag.contains(" ") ? " " : "";
        return before + (flag.contains("0") ? "0".repeat(Math.max(0, width - s.length() - before.length() - (around ? 1 : 0))) : "") + s + (around ? ")" : "");
    }
}
