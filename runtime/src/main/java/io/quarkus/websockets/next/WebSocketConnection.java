package io.quarkus.websockets.next;

import io.smallrye.mutiny.Uni;
import io.vertx.core.buffer.Buffer;
import java.util.Map;
import togo.web.Js;

/** The line to a WebSocket of the page. Nothing leaves the visitor's computer. */
public final class WebSocketConnection {

    private final int id;
    private final HandshakeRequest request;
    private final Map<String, String> given;
    private final UserData data = new UserData();
    private boolean open = true;

    /** Only for Server. */
    public WebSocketConnection(int id, String path, String query, Map<String, String> given) {
        this.id = id;
        this.request = new HandshakeRequest(path, query);
        this.given = given;
    }

    public String id() {
        return String.valueOf(id);
    }

    public String pathParam(String name) {
        return given.get(name);
    }

    public HandshakeRequest handshakeRequest() {
        return request;
    }

    public UserData userData() {
        return data;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isClosed() {
        return !open;
    }

    private void check() {
        if (!open) {
            throw new IllegalStateException("WebSocket is closed");
        }
    }

    private org.teavm.jso.JSObject message(String kind) {
        var m = Js.object();
        Js.put(m, "kind", kind);
        Js.put(m, "id", id);
        return m;
    }

    public void sendTextAndAwait(String text) {
        check();
        var m = message("message");
        Js.put(m, "data", text);
        Js.tell(m);
    }

    public <T> void sendTextAndAwait(T thing) {
        sendTextAndAwait(togo.web.Json.write(thing));
    }

    public void sendBinaryAndAwait(Buffer bytes) {
        sendBinaryAndAwait(bytes.getBytes());
    }

    public void sendBinaryAndAwait(byte[] bytes) {
        check();
        Js.tell(message("message"), "data", Js.memory(bytes));
    }

    public Uni<Void> sendText(String text) {
        return Uni.of(() -> sendTextAndAwait(text));
    }

    public <T> Uni<Void> sendText(T thing) {
        return Uni.of(() -> sendTextAndAwait(thing));
    }

    public Uni<Void> sendBinary(Buffer bytes) {
        return Uni.of(() -> sendBinaryAndAwait(bytes));
    }

    public Uni<Void> sendBinary(byte[] bytes) {
        return Uni.of(() -> sendBinaryAndAwait(bytes));
    }

    public void closeAndAwait() {
        closeAndAwait(CloseReason.NORMAL);
    }

    public void closeAndAwait(CloseReason reason) {
        if (open) {
            open = false;
            var m = message("closed");
            Js.put(m, "code", reason.getCode());
            Js.put(m, "reason", reason.getMessage() == null ? "" : reason.getMessage());
            Js.tell(m);
            togo.web.Server.gone(this, reason);
        }
    }

    public Uni<Void> close() {
        return Uni.of(this::closeAndAwait);
    }

    public Uni<Void> close(CloseReason reason) {
        return Uni.of(() -> closeAndAwait(reason));
    }
}
