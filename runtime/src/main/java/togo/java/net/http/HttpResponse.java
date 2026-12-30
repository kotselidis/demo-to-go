package togo.java.net.http;

import togo.java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.teavm.jso.JSObject;

public final class HttpResponse<T> {

    /** Makes something out of the bytes. */
    public interface BodyHandler<T> {
        T read(HttpResponse<T> of, byte[] bytes) throws IOException;
    }

    public static final class BodyHandlers {

        public static BodyHandler<String> ofString() {
            return ofString(StandardCharsets.UTF_8);
        }

        public static BodyHandler<String> ofString(Charset letters) {
            return (r, b) -> new String(b, letters);
        }

        public static BodyHandler<byte[]> ofByteArray() {
            return (r, b) -> b;
        }

        public static BodyHandler<InputStream> ofInputStream() {
            return (r, b) -> new ByteArrayInputStream(b);
        }

        public static BodyHandler<Stream<String>> ofLines() {
            return (r, b) -> new String(b, StandardCharsets.UTF_8).lines();
        }

        public static BodyHandler<Path> ofFile(Path file) {
            return (r, b) -> Files.write(file, b);
        }

        public static BodyHandler<Void> discarding() {
            return (r, b) -> null;
        }
    }

    private final int status;
    private final HttpHeaders headers;
    private final HttpRequest request;
    T body;

    HttpResponse(int status, JSObject headers, HttpRequest request) {
        this.status = status;
        this.headers = new HttpHeaders(headers);
        this.request = request;
    }

    public int statusCode() {
        return status;
    }

    public T body() {
        return body;
    }

    public HttpHeaders headers() {
        return headers;
    }

    public URI uri() {
        return request.uri();
    }

    public HttpRequest request() {
        return request;
    }
}
