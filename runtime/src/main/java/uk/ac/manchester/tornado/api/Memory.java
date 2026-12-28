package uk.ac.manchester.tornado.api;

import org.teavm.jso.typedarrays.ArrayBufferView;
import togo.web.Js;
import uk.ac.manchester.tornado.api.types.arrays.TornadoNativeArray;

/** Finds the memory of whatever Java gives to a kernel. */
final class Memory {

    private Memory() {
    }

    static boolean isNumber(Object o) {
        return o instanceof Number || o instanceof Boolean || o instanceof Character;
    }

    static ArrayBufferView of(Object o) {
        return switch (o) {
            case TornadoNativeArray a -> a.memory();
            case int[] a -> Js.memory(a);
            case float[] a -> Js.memory(a);
            case byte[] a -> Js.memory(a);
            case short[] a -> Js.memory(a);
            case null -> throw new IllegalArgumentException("A kernel cannot get null");
            default -> throw new IllegalArgumentException("A kernel in the browser cannot get a " + o.getClass().getName());
        };
    }

    /** The words that a kernel reads a number from. */
    static int[] words(Object number) {
        return switch (number) {
            case Integer i -> new int[] {i};
            case Float f -> new int[] {Float.floatToRawIntBits(f)};
            case Short s -> new int[] {s};
            case Byte b -> new int[] {b};
            case Character c -> new int[] {c};
            case Boolean b -> new int[] {b ? 1 : 0};
            case Long l -> new int[] {(int) (long) l, (int) (l >> 32)};
            default -> throw new IllegalArgumentException("A kernel in the browser cannot get a " + number.getClass().getName());
        };
    }
}
