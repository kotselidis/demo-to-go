package tools.jackson.databind;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import togo.web.Json;

/** A part of some JSON. */
public final class JsonNode implements Iterable<JsonNode> {

    private static final JsonNode MISSING = new JsonNode(null);

    private final Object value; // a map, a list, a text, a number, true or false, or null

    /** Only for Json. */
    public JsonNode(Object value) {
        this.value = value;
    }

    @SuppressWarnings("unchecked")
    private Map<String, JsonNode> map() {
        return value instanceof Map<?, ?> ? (Map<String, JsonNode>) value : Map.of();
    }

    @SuppressWarnings("unchecked")
    private List<JsonNode> list() {
        return value instanceof List<?> ? (List<JsonNode>) value : List.of();
    }

    public JsonNode get(String name) {
        return map().get(name);
    }

    public JsonNode get(int at) {
        return at >= 0 && at < list().size() ? list().get(at) : null;
    }

    public JsonNode path(String name) {
        var found = get(name);
        return found == null ? MISSING : found;
    }

    public JsonNode path(int at) {
        var found = get(at);
        return found == null ? MISSING : found;
    }

    public boolean has(String name) {
        return map().containsKey(name);
    }

    public boolean hasNonNull(String name) {
        return has(name) && !get(name).isNull();
    }

    public int size() {
        return map().size() + list().size();
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public boolean isObject() {
        return value instanceof Map;
    }

    public boolean isArray() {
        return value instanceof List;
    }

    public boolean isNumber() {
        return value instanceof Number;
    }

    public boolean isString() {
        return value instanceof String;
    }

    public boolean isTextual() {
        return isString();
    }

    public boolean isBoolean() {
        return value instanceof Boolean;
    }

    public boolean isMissingNode() {
        return this == MISSING;
    }

    public boolean isNull() {
        return value == null && this != MISSING;
    }

    public Set<Map.Entry<String, JsonNode>> properties() {
        return map().entrySet();
    }

    @Override
    public Iterator<JsonNode> iterator() {
        return isObject() ? map().values().iterator() : list().iterator();
    }

    public String asString() {
        return value == null || isObject() || isArray() ? "" : value.toString();
    }

    public String asString(String otherwise) {
        return value == null || isObject() || isArray() ? otherwise : value.toString();
    }

    public String asText() {
        return asString();
    }

    public String asText(String otherwise) {
        return asString(otherwise);
    }

    public String stringValue() {
        return value instanceof String s ? s : null;
    }

    public double asDouble() {
        return asDouble(0);
    }

    public double asDouble(double otherwise) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return value instanceof String s ? Double.parseDouble(s.strip()) : value instanceof Boolean b ? b ? 1 : 0 : otherwise;
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    public long asLong() {
        return asLong(0);
    }

    public long asLong(long otherwise) {
        return value instanceof Long l ? l : (long) asDouble(otherwise);
    }

    public int asInt() {
        return asInt(0);
    }

    public int asInt(int otherwise) {
        return (int) asLong(otherwise);
    }

    public boolean asBoolean() {
        return asBoolean(false);
    }

    public boolean asBoolean(boolean otherwise) {
        return value instanceof Boolean b ? b : value instanceof Number n ? n.doubleValue() != 0 : "true".equals(value) || !"false".equals(value) && otherwise;
    }

    /** As maps, lists, texts and numbers. */
    public Object plain() {
        if (isObject()) {
            var all = new LinkedHashMap<String, Object>();
            map().forEach((k, v) -> all.put(k, v.plain()));
            return all;
        }
        if (isArray()) {
            var all = new ArrayList<Object>();
            list().forEach(v -> all.add(v.plain()));
            return all;
        }
        return value instanceof Long l && l == (int) (long) l ? (Object) (int) (long) l : value;
    }

    @Override
    public String toString() {
        return Json.write(value);
    }
}
