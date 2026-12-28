package togo.java.net.http;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HttpRequest {

    public record BodyPublisher(byte[] bytes) {
    }

    public static final class BodyPublishers {

        public static BodyPublisher ofString(String text) {
            return new BodyPublisher(text.getBytes(StandardCharsets.UTF_8));
        }

        public static BodyPublisher ofByteArray(byte[] bytes) {
            return new BodyPublisher(bytes);
        }

        public static BodyPublisher noBody() {
            return new BodyPublisher(null);
        }
    }

    public static final class Builder {

        private final HttpRequest request = new HttpRequest();

        public Builder uri(URI uri) {
            request.uri = uri;
            return this;
        }

        public Builder header(String name, String value) {
            request.headers.put(name, value);
            return this;
        }

        public Builder setHeader(String name, String value) {
            return header(name, value);
        }

        public Builder timeout(Duration time) {
            request.patience = time.toMillis();
            return this;
        }

        public Builder GET() {
            return method("GET", new BodyPublisher(null));
        }

        public Builder POST(BodyPublisher body) {
            return method("POST", body);
        }

        public Builder method(String method, BodyPublisher body) {
            request.method = method;
            request.body = body.bytes();
            return this;
        }

        public HttpRequest build() {
            return request;
        }
    }

    URI uri;
    String method = "GET";
    byte[] body;
    double patience;
    final Map<String, String> headers = new LinkedHashMap<>();

    private HttpRequest() {
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static Builder newBuilder(URI uri) {
        return new Builder().uri(uri);
    }

    public URI uri() {
        return uri;
    }

    public String method() {
        return method;
    }
}
