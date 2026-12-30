package togo.web;

import java.io.InputStream;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import togo.java.io.ByteArrayInputStream;
import uk.ac.manchester.tornado.api.types.arrays.TornadoNativeArray;

/** The files that were beside the classes of the demo. They are fetched when Java wants them. */
public final class Resources {

    private Resources() {
    }

    /** @return null if there is no such file, as in Java */
    public static InputStream open(String name) {
        String place = place(name);
        return place == null ? null : new ByteArrayInputStream(fetch(place));
    }

    /** @return the address of a file, or null if there is no such file */
    public static java.net.URL where(String name) {
        String place = place(name);
        try {
            return place == null ? null : new java.net.URL(Js.place(place));
        } catch (java.net.MalformedURLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** For large files: the browser unpacks what is packed with gzip, much faster than Java does here. @param name as in getResourceAsStream, without the slash at the start @param progress hears how many bytes have come @return null if there is no such file */
    public static byte[] fetchNamed(String name, java.util.function.LongConsumer progress) {
        String place = place(name);
        return place == null ? null : fetch(place, progress);
    }

    /** @return the bytes of a file of the site */
    public static byte[] fetch(String place) {
        return Js.bytes(Js.await(get(Js.place(place))));
    }

    /** Fetches a large file of the site. A file that was packed with gzip is unpacked by the browser on its way. @param progress hears how many bytes have come */
    public static byte[] fetch(String place, java.util.function.LongConsumer progress) {
        return Js.bytes(Js.await(stream(Js.place(place), bytes -> progress.accept((long) bytes))));
    }

    /** For large arrays that Java does not need again after the first execution has sent them to the graphics card: gives Java's copy back to the browser. The kernels keep theirs. */
    public static void giveBack(TornadoNativeArray array) {
        detach(array.memory());
    }

    @JSBody(params = "array", script = "structuredClone(array.buffer, { transfer: [array.buffer] });")
    private static native void detach(JSObject array);

    @JSFunctor
    private interface Count extends JSObject {
        void is(double bytes);
    }

    @JSBody(params = {"url", "count"}, script = "return fetch(url).then(async function(answer_) {"
            + " if (!answer_.ok) throw new Error(url + ' is missing (' + answer_.status + ')');"
            + " var from_ = answer_.body.getReader(), first_ = await from_.read(), sum_ = 0;"
            + " var packed_ = !first_.done && first_.value.length > 1 && first_.value[0] === 0x1f && first_.value[1] === 0x8b;"
            + " var stream_ = new ReadableStream({ async pull(to_) { var next_ = first_ || await from_.read(); first_ = null; if (next_.done) { to_.close(); return; } sum_ += next_.value.length; count(sum_); to_.enqueue(next_.value); } });"
            + " return new Response(packed_ ? stream_.pipeThrough(new DecompressionStream('gzip')) : stream_).arrayBuffer(); });")
    private static native JSObject stream(String url, Count count);

    @JSBody(params = "name", script = "var files_ = togo.setup.resources; return Object.prototype.hasOwnProperty.call(files_, name) ? files_[name] : null;")
    private static native String place(String name);

    @JSBody(params = "url", script = "return fetch(url).then(function(answer_) { if (!answer_.ok) throw new Error(url + ' is missing (' + answer_.status + ')'); return answer_.arrayBuffer(); });")
    private static native JSObject get(String url);
}
