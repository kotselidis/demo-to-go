package togo.web;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.ArrayBufferView;

/** The small steps between Java and JavaScript. TeaVM gives short names to the parameters, so names that the JavaScript makes itself end with _. */
public final class Js {

    @JSFunctor
    public interface Done extends JSObject {
        void with(JSObject result);
    }

    @JSFunctor
    public interface Failed extends JSObject {
        void because(String why);
    }

    private Js() {
    }

    /** Waits until a promise is kept. The other threads of Java go on meanwhile. */
    public static JSObject await(JSObject promise) {
        return wait(promise);
    }

    @Async
    private static native JSObject wait(JSObject promise);

    private static void wait(JSObject promise, AsyncCallback<JSObject> back) {
        then(promise, back::complete, why -> back.error(new Broken(why)));
    }

    @JSBody(params = {"promise", "done", "failed"}, script = "promise.then(function(result_) { done(result_ === undefined ? null : result_); }, function(why_) { failed(String(why_ && why_.message || why_)); });")
    private static native void then(JSObject promise, Done done, Failed failed);

    /** What a broken promise says. */
    public static final class Broken extends RuntimeException {
        Broken(String why) {
            super(why);
        }
    }

    @JSBody(script = "return {};")
    public static native JSObject object();

    @JSBody(script = "return [];")
    public static native JSObject list();

    @JSBody(params = {"to", "name", "value"}, script = "to[name] = value;")
    public static native void put(JSObject to, String name, JSObject value);

    @JSBody(params = {"to", "name", "value"}, script = "to[name] = value;")
    public static native void put(JSObject to, String name, String value);

    @JSBody(params = {"to", "name", "value"}, script = "to[name] = value;")
    public static native void put(JSObject to, String name, double value);

    @JSBody(params = {"to", "name", "value"}, script = "to[name] = value;")
    public static native void put(JSObject to, String name, boolean value);

    @JSBody(params = {"list", "value"}, script = "list.push(value);")
    public static native void add(JSObject list, JSObject value);

    @JSBody(params = {"list", "value"}, script = "list.push(value);")
    public static native void add(JSObject list, String value);

    @JSBody(params = {"list", "value"}, script = "list.push(value);")
    public static native void add(JSObject list, double value);

    @JSBody(params = {"from", "name"}, script = "var value_ = from[name]; return value_ === undefined ? null : value_;")
    public static native JSObject get(JSObject from, String name);

    @JSBody(params = {"from", "name"}, script = "var value_ = from[name]; return value_ === undefined || value_ === null ? null : String(value_);")
    public static native String text(JSObject from, String name);

    @JSBody(params = {"from", "name"}, script = "return Number(from[name] || 0);")
    public static native double number(JSObject from, String name);

    @JSBody(params = {"list"}, script = "return list.length;")
    public static native int length(JSObject list);

    @JSBody(params = {"list", "at"}, script = "return list[at];")
    public static native JSObject at(JSObject list, int at);

    @JSBody(params = {"list", "at"}, script = "return String(list[at]);")
    public static native String textAt(JSObject list, int at);

    @JSBody(params = {"list", "at"}, script = "return Number(list[at]);")
    public static native double numberAt(JSObject list, int at);

    /** The memory of an array of Java itself, not a copy. */
    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef byte[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef short[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef char[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef int[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef long[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef float[] array);

    @JSBody(params = "array", script = "return array;")
    public static native ArrayBufferView memory(@JSByRef double[] array);

    /** Bytes from JavaScript, in a new array of Java. */
    public static byte[] bytes(JSObject from) {
        var to = new byte[(int) number(from, "byteLength")];
        copy(from, memory(to));
        return to;
    }

    @JSBody(params = {"from", "to"}, script = "to.set(from instanceof ArrayBuffer ? new Int8Array(from) : new Int8Array(from.buffer, from.byteOffset, from.byteLength));")
    private static native void copy(JSObject from, JSObject to);

    /** A message for the page. */
    @JSBody(params = "message", script = "togo.tell(message);")
    public static native void tell(JSObject message);

    /** Sends bytes to the page. They are copied, because Java may change its array right after this. */
    @JSBody(params = {"message", "name", "bytes"}, script = "var copy_ = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength); message[name] = copy_; togo.tell(message, [copy_]);")
    public static native void tell(JSObject message, String name, JSObject bytes);

    /** Tells the visitor that something does not work. */
    @JSBody(params = "text", script = "togo.tell({ kind: 'trouble', text: text });")
    public static native void trouble(String text);

    @JSBody(params = "path", script = "return new URL(path, togo.site).href;")
    public static native String place(String path);

    @JSBody(params = "name", script = "return togo.setup[name];")
    public static native JSObject setup(String name);

    @JSBody(params = "text", script = "return JSON.parse(text);")
    public static native JSObject parse(String text);

    /** What a % b leaves. The tool puts this in the place of every % for float and double. */
    public static double rest(double a, double b) {
        return left(a, b);
    }

    public static float rest(float a, float b) {
        return (float) left(a, b);
    }

    /** The nearest float. The tool puts this behind every calculation with float. */
    public static float round(float exact) {
        return fround(exact);
    }

    @JSBody(params = "a", script = "return Math.fround(a);")
    private static native float fround(float a);

    @JSBody(params = {"a", "b"}, script = "return a % b;")
    private static native double left(double a, double b);
}
