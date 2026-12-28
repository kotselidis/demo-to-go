package togo.java.util;

import java.util.Objects;

public final class HexFormat {

    private static final HexFormat PLAIN = new HexFormat("", "", "", false);

    private final String between, before, after;
    private final boolean upper;

    private HexFormat(String between, String before, String after, boolean upper) {
        this.between = Objects.requireNonNull(between);
        this.before = Objects.requireNonNull(before);
        this.after = Objects.requireNonNull(after);
        this.upper = upper;
    }

    public static HexFormat of() {
        return PLAIN;
    }

    public static HexFormat ofDelimiter(String between) {
        return new HexFormat(between, "", "", false);
    }

    public HexFormat withDelimiter(String text) {
        return new HexFormat(text, before, after, upper);
    }

    public HexFormat withPrefix(String text) {
        return new HexFormat(between, text, after, upper);
    }

    public HexFormat withSuffix(String text) {
        return new HexFormat(between, before, text, upper);
    }

    public HexFormat withUpperCase() {
        return new HexFormat(between, before, after, true);
    }

    public HexFormat withLowerCase() {
        return new HexFormat(between, before, after, false);
    }

    public String formatHex(byte[] all) {
        return formatHex(all, 0, all.length);
    }

    public String formatHex(byte[] all, int from, int to) {
        Objects.checkFromToIndex(from, to, all.length);
        var out = new StringBuilder();
        for (int i = from; i < to; i++) {
            out.append(i > from ? between : "").append(before).append(digits(all[i], 2)).append(after);
        }
        return out.toString();
    }

    public byte[] parseHex(CharSequence text) {
        if (text.length() == 0) {
            return new byte[0];
        }
        int each = before.length() + 2 + after.length(), step = each + between.length();
        if ((text.length() + between.length()) % step != 0) {
            throw new IllegalArgumentException("string is incorrect length: " + text.length());
        }
        var out = new byte[(text.length() + between.length()) / step];
        for (int i = 0; i < out.length; i++) {
            int at = i * step;
            expect(text, at, before);
            at += before.length();
            out[i] = (byte) (fromHexDigit(text.charAt(at)) << 4 | fromHexDigit(text.charAt(at + 1)));
            expect(text, at + 2, after);
            if (i < out.length - 1) {
                expect(text, at + 2 + after.length(), between);
            }
        }
        return out;
    }

    private static void expect(CharSequence text, int at, String what) {
        if (!text.subSequence(at, at + what.length()).toString().equals(what)) {
            throw new IllegalArgumentException("found: \"" + text.subSequence(at, at + what.length()) + "\", expected: \"" + what + "\", index: " + at);
        }
    }

    public static boolean isHexDigit(int letter) {
        return letter >= '0' && letter <= '9' || letter >= 'a' && letter <= 'f' || letter >= 'A' && letter <= 'F';
    }

    public static int fromHexDigit(int letter) {
        if (!isHexDigit(letter)) {
            throw new NumberFormatException("not a hexadecimal digit: \"" + (char) letter + "\" = " + letter);
        }
        return letter <= '9' ? letter - '0' : (letter | 32) - 'a' + 10;
    }

    public static int fromHexDigits(CharSequence text) {
        if (text.length() > 8) {
            throw new IllegalArgumentException("string is empty or contains more than 8 characters");
        }
        return (int) fromHexDigitsToLong(text);
    }

    public static long fromHexDigitsToLong(CharSequence text) {
        if (text.length() > 16) {
            throw new IllegalArgumentException("string is empty or contains more than 16 characters");
        }
        long value = 0;
        for (int i = 0; i < text.length(); i++) {
            value = value << 4 | fromHexDigit(text.charAt(i));
        }
        return value;
    }

    private String digits(long value, int count) {
        var out = new char[count];
        for (int i = count; i-- > 0; value >>>= 4) {
            out[i] = (upper ? "0123456789ABCDEF" : "0123456789abcdef").charAt((int) (value & 15));
        }
        return new String(out);
    }

    public String toHexDigits(byte value) {
        return digits(value, 2);
    }

    public String toHexDigits(char value) {
        return digits(value, 4);
    }

    public String toHexDigits(short value) {
        return digits(value, 4);
    }

    public String toHexDigits(int value) {
        return digits(value, 8);
    }

    public String toHexDigits(long value) {
        return digits(value, 16);
    }

    public String toHexDigits(long value, int count) {
        return digits(value, count);
    }
}
