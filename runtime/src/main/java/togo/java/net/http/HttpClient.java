package togo.java.net.http;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.Executor;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import togo.java.util.concurrent.CompletableFuture;
import togo.web.Js;

/** Asks other servers with the browser's fetch. They answer only if they allow pages to ask (CORS). */
public final class HttpClient implements AutoCloseable {

    public enum Redirect {
        NEVER, ALWAYS, NORMAL
    }

    public enum Version {
        HTTP_1_1, HTTP_2
    }

    public static final class Builder {

        public Builder followRedirects(Redirect how) {
            return this;
        }

        public Builder connectTimeout(Duration time) {
            return this;
        }

        public Builder version(Version version) {
            return this;
        }

        public Builder executor(Executor by) {
            return this;
        }

        public HttpClient build() {
            return new HttpClient();
        }
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static HttpClient newHttpClient() {
        return new HttpClient();
    }

    public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        var headers = Js.object();
        request.headers.forEach((name, value) -> Js.put(headers, name, value));
        try {
            var answer = Js.await(fetch(request.uri().toString(), request.method, headers, request.body == null ? null : Js.memory(request.body), request.patience));
            var result = new HttpResponse<T>((int) Js.number(answer, "status"), Js.get(answer, "headers"), request);
            result.body = handler.read(result, Js.bytes(Js.get(answer, "body")));
            return result;
        } catch (Js.Broken e) {
            Js.trouble("This page cannot get what it wants from " + request.uri().getHost() + ".");
            throw new IOException(request.uri().getHost() + " gave no answer to this page: " + e.getMessage());
        }
    }

    public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return send(request, handler);
            } catch (IOException | InterruptedException e) {
                throw new java.util.concurrent.CompletionException(e);
            }
        });
    }

    @JSBody(params = {"url", "method", "headers", "body", "patience"}, script = "delete headers['User-Agent']; return fetch(url, { method: method, headers: headers, body: body || undefined, signal: patience > 0 ? AbortSignal.timeout(patience) : undefined })"
            + ".then(function(answer_) { return answer_.arrayBuffer().then(function(bytes_) { var all_ = {}; answer_.headers.forEach(function(value_, name_) { all_[name_.toLowerCase()] = value_; }); return { status: answer_.status, headers: all_, body: bytes_ }; }); });")
    private static native JSObject fetch(String url, String method, JSObject headers, JSObject body, double patience);

    @Override
    public void close() {
    }
}
