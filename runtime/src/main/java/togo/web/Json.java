package togo.web;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;

/** Writes and reads JSON. For each record of the demo, the tool has written down how. */
public final class Json {

    private record Shape(BiConsumer<Object, Out> write, Function<JsonNode, Object> read) {
    }

    private static final Map<Class<?>, Shape> SHAPES = new HashMap<>();

    private Json() {
    }

    @SuppressWarnings("unchecked")
    public static <T> void shape(Class<T> of, BiConsumer<T, Out> write, Function<JsonNode, T> read) {
        SHAPES.put(of, new Shape((BiConsumer<Object, Out>) write, (Function<JsonNode, Object>) (Function<?, ?>) read));
    }

    /** Where the parts of a record go. */
    public static final class Out {

        private final StringBuilder all = new StringBuilder();
        private boolean first;

        public Out put(String name, Object value) {
            if (!first) {
                all.append(',');
            }
            first = false;
            text(name);
            all.append(':');
            value(value);
            return this;
        }

        private void value(Object value) {
            switch (value) {
                case null -> all.append("null");
                case String s -> text(s);
                case Double d -> all.append(Double.isNaN(d) || Double.isInfinite(d) ? "\"" + d + "\"" : d);
                case Float f -> all.append(Float.isNaN(f) || Float.isInfinite(f) ? "\"" + f + "\"" : f);
                case Number n -> all.append(n);
                case Boolean b -> all.append(b);
                case Character c -> text(c.toString());
                case Enum<?> e -> text(e.toString());
                case JsonNode n -> all.append(n);
                case Optional<?> o -> value(o.orElse(null));
                case Map<?, ?> m -> {
                    all.append('{');
                    first = true;
                    m.forEach((k, v) -> put(String.valueOf(k), v));
                    all.append('}');
                    first = false;
                }
                case Collection<?> c -> list(c.toArray());
                case Object[] a -> list(a);
                case int[] a -> {
                    var some = new Object[a.length];
                    for (int i = 0; i < a.length; i++) {
                        some[i] = a[i];
                    }
                    list(some);
                }
                case long[] a -> {
                    var some = new Object[a.length];
                    for (int i = 0; i < a.length; i++) {
                        some[i] = a[i];
                    }
                    list(some);
                }
                case float[] a -> {
                    var some = new Object[a.length];
                    for (int i = 0; i < a.length; i++) {
                        some[i] = a[i];
                    }
                    list(some);
                }
                case double[] a -> {
                    var some = new Object[a.length];
                    for (int i = 0; i < a.length; i++) {
                        some[i] = a[i];
                    }
                    list(some);
                }
                case boolean[] a -> {
                    var some = new Object[a.length];
                    for (int i = 0; i < a.length; i++) {
                        some[i] = a[i];
                    }
                    list(some);
                }
                case byte[] a -> text(java.util.Base64.getEncoder().encodeToString(a));
                default -> {
                    all.append('{');
                    first = true;
                    of(value.getClass()).write.accept(value, this);
                    all.append('}');
                    first = false;
                }
            }
        }

        private void list(Object[] values) {
            all.append('[');
            for (int i = 0; i < values.length; i++) {
                if (i > 0) {
                    all.append(',');
                }
                value(values[i]);
            }
            all.append(']');
        }

        private void text(String text) {
            all.append('"');
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                switch (c) {
                    case '"' -> all.append("\\\"");
                    case '\\' -> all.append("\\\\");
                    case '\n' -> all.append("\\n");
                    case '\r' -> all.append("\\r");
                    case '\t' -> all.append("\\t");
                    default -> {
                        if (c < ' ') {
                            all.append("\\u00").append(Character.forDigit(c >> 4, 16)).append(Character.forDigit(c & 15, 16));
                        } else {
                            all.append(c);
                        }
                    }
                }
            }
            all.append('"');
        }
    }

    private static Shape of(Class<?> type) {
        var shape = SHAPES.get(type);
        if (shape == null) {
            throw new IllegalArgumentException("Nobody has said how " + type.getName() + " looks as JSON. Records, maps and lists work in the browser");
        }
        return shape;
    }

    public static String write(Object value) {
        var out = new Out();
        out.value(value);
        return out.all.toString();
    }

    public static JsonNode parse(String text) {
        return new Parser(text).all();
    }

    /** From a part of a record's JSON. The type is the one that Java wants. */
    @SuppressWarnings("unchecked")
    public static <T> T read(JsonNode from, Class<T> type) {
        if (type == JsonNode.class) {
            return (T) from;
        }
        if (from == null || from.isNull()) {
            return null;
        }
        Object value;
        if (type == String.class) {
            value = from.asString();
        } else if (type == Integer.class) {
            value = from.asInt();
        } else if (type == Long.class) {
            value = from.asLong();
        } else if (type == Double.class) {
            value = from.asDouble();
        } else if (type == Float.class) {
            value = (float) from.asDouble();
        } else if (type == Boolean.class) {
            value = from.asBoolean();
        } else if (type == Object.class || type == Map.class || type == java.util.List.class) {
            value = from.plain();
        } else if (type == int[].class) {
            var a = new int[from.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = from.get(i).asInt();
            }
            value = a;
        } else if (type == long[].class) {
            var a = new long[from.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = from.get(i).asLong();
            }
            value = a;
        } else if (type == boolean[].class) {
            var a = new boolean[from.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = from.get(i).asBoolean();
            }
            value = a;
        } else if (type == byte[].class) {
            value = java.util.Base64.getDecoder().decode(from.asString());
        } else if (type == double[].class) {
            var a = new double[from.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = from.get(i).asDouble();
            }
            value = a;
        } else if (type == float[].class) {
            var a = new float[from.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = (float) from.get(i).asDouble();
            }
            value = a;
        } else {
            if (!from.isObject()) {
                throw new IllegalArgumentException("A " + type.getName() + " cannot be made from " + from);
            }
            value = of(type).read.apply(from);
        }
        return (T) value;
    }

    private static final JsonNode NOTHING = new JsonNode(null);

    /** For numbers that are not there. */
    public static JsonNode part(JsonNode from) {
        return from == null ? NOTHING : from;
    }

    public static <E extends Enum<E>> E choice(JsonNode from, E[] all) {
        if (from == null || from.isNull()) {
            return null;
        }
        for (var one : all) {
            if (one.toString().equals(from.asString())) {
                return one;
            }
        }
        throw new IllegalArgumentException(from + " is none of " + java.util.Arrays.toString(all));
    }

    public static <T> T never(String type) {
        throw new IllegalArgumentException("A " + type + " cannot be read from JSON in the browser");
    }

    public static <T> java.util.Set<T> set(java.util.List<T> from) {
        return from == null ? null : new java.util.LinkedHashSet<>(from);
    }

    public static <T> java.util.List<T> list(JsonNode from, Function<JsonNode, T> each) {
        if (from == null || from.isNull()) {
            return null;
        }
        var all = new java.util.ArrayList<T>();
        from.forEach(n -> all.add(each.apply(n)));
        return all;
    }

    public static <T> T[] array(JsonNode from, Function<JsonNode, T> each, java.util.function.IntFunction<T[]> make) {
        var all = list(from, each);
        return all == null ? null : all.toArray(make.apply(0));
    }

    public static <T> Map<String, T> map(JsonNode from, Function<JsonNode, T> each) {
        if (from == null || from.isNull()) {
            return null;
        }
        var all = new LinkedHashMap<String, T>();
        from.properties().forEach(e -> all.put(e.getKey(), each.apply(e.getValue())));
        return all;
    }

    private static final class Parser {

        private final String text;
        private int at;

        Parser(String text) {
            this.text = text;
        }

        JsonNode all() {
            var node = value();
            space();
            if (at < text.length()) {
                throw wrong();
            }
            return node;
        }

        private IllegalArgumentException wrong() {
            return new IllegalArgumentException("This is not JSON, at letter " + at);
        }

        private void space() {
            while (at < text.length() && text.charAt(at) <= ' ') {
                at++;
            }
        }

        private char next() {
            space();
            if (at >= text.length()) {
                throw wrong();
            }
            return text.charAt(at);
        }

        private JsonNode word(String word, Object value) {
            if (!text.startsWith(word, at)) {
                throw wrong();
            }
            at += word.length();
            return new JsonNode(value);
        }

        private JsonNode value() {
            char c = next();
            switch (c) {
                case '{' -> {
                    var all = new LinkedHashMap<String, JsonNode>();
                    at++;
                    if (next() == '}') {
                        at++;
                        return new JsonNode(all);
                    }
                    while (true) {
                        if (next() != '"') {
                            throw wrong();
                        }
                        String name = string();
                        if (next() != ':') {
                            throw wrong();
                        }
                        at++;
                        all.put(name, value());
                        char then = next();
                        at++;
                        if (then == '}') {
                            return new JsonNode(all);
                        }
                        if (then != ',') {
                            throw wrong();
                        }
                    }
                }
                case '[' -> {
                    var all = new java.util.ArrayList<JsonNode>();
                    at++;
                    if (next() == ']') {
                        at++;
                        return new JsonNode(all);
                    }
                    while (true) {
                        all.add(value());
                        char then = next();
                        at++;
                        if (then == ']') {
                            return new JsonNode(all);
                        }
                        if (then != ',') {
                            throw wrong();
                        }
                    }
                }
                case '"' -> {
                    return new JsonNode(string());
                }
                case 't' -> {
                    return word("true", true);
                }
                case 'f' -> {
                    return word("false", false);
                }
                case 'n' -> {
                    return word("null", null);
                }
                default -> {
                    int from = at;
                    boolean whole = true;
                    for (; at < text.length() && "+-0123456789.eE".indexOf(text.charAt(at)) >= 0; at++) {
                        whole &= ".eE".indexOf(text.charAt(at)) < 0;
                    }
                    if (from == at) {
                        throw wrong();
                    }
                    String number = text.substring(from, at);
                    return new JsonNode(whole && number.length() < 19 ? (Object) Long.valueOf(number) : Double.valueOf(number));
                }
            }
        }

        private String string() {
            var out = new StringBuilder();
            for (at++;; at++) {
                if (at >= text.length()) {
                    throw wrong();
                }
                char c = text.charAt(at);
                if (c == '"') {
                    at++;
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (++at >= text.length()) {
                    throw wrong();
                }
                switch (text.charAt(at)) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'r' -> out.append('\r');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        if (at + 4 >= text.length()) {
                            throw wrong();
                        }
                        out.append((char) Integer.parseInt(text.substring(at + 1, at + 5), 16));
                        at += 4;
                    }
                    default -> out.append(text.charAt(at));
                }
            }
        }
    }
}
