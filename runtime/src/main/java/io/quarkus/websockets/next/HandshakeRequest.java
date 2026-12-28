package io.quarkus.websockets.next;

public final class HandshakeRequest {

    private final String path, query;

    HandshakeRequest(String path, String query) {
        this.path = path;
        this.query = query;
    }

    public String path() {
        return path;
    }

    public String query() {
        return query;
    }

    /** The page and its Java belong together, so there is nothing to tell but where they are. */
    public String header(String name) {
        return togo.web.Server.header(name);
    }
}
