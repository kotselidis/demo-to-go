package io.quarkus.websockets.next;

import java.util.HashMap;
import java.util.Map;

public final class UserData {

    public record TypedKey<T>(String value) {
        public static TypedKey<Integer> forInt(String name) {
            return new TypedKey<>(name);
        }

        public static TypedKey<Long> forLong(String name) {
            return new TypedKey<>(name);
        }

        public static TypedKey<String> forString(String name) {
            return new TypedKey<>(name);
        }

        public static TypedKey<Boolean> forBoolean(String name) {
            return new TypedKey<>(name);
        }
    }

    private final Map<String, Object> all = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> T get(TypedKey<T> key) {
        return (T) all.get(key.value());
    }

    @SuppressWarnings("unchecked")
    public <T> T put(TypedKey<T> key, T value) {
        return (T) all.put(key.value(), value);
    }

    @SuppressWarnings("unchecked")
    public <T> T remove(TypedKey<T> key) {
        return (T) all.remove(key.value());
    }

    public int size() {
        return all.size();
    }

    public void clear() {
        all.clear();
    }
}
