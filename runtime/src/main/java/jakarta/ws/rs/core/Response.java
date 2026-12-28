package jakarta.ws.rs.core;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Response {

    public enum Status {
        OK(200), CREATED(201), ACCEPTED(202), NO_CONTENT(204), NOT_MODIFIED(304), BAD_REQUEST(400), UNAUTHORIZED(401), FORBIDDEN(403), NOT_FOUND(404), CONFLICT(409), GONE(410), TOO_MANY_REQUESTS(429), INTERNAL_SERVER_ERROR(500), SERVICE_UNAVAILABLE(503);

        private final int code;

        Status(int code) {
            this.code = code;
        }

        public int getStatusCode() {
            return code;
        }
    }

    public static final class ResponseBuilder {

        private final int status;
        private Object entity;
        private final Map<String, String> headers = new LinkedHashMap<>();

        private ResponseBuilder(int status) {
            this.status = status;
        }

        public ResponseBuilder entity(Object entity) {
            this.entity = entity;
            return this;
        }

        public ResponseBuilder header(String name, Object value) {
            headers.put(name.equalsIgnoreCase("Content-Type") ? "Content-Type" : name, String.valueOf(value));
            return this;
        }

        public ResponseBuilder type(String type) {
            return header("Content-Type", type);
        }

        public Response build() {
            return new Response(status, entity, headers);
        }
    }

    private final int status;
    private final Object entity;
    private final Map<String, String> headers;

    private Response(int status, Object entity, Map<String, String> headers) {
        this.status = status;
        this.entity = entity;
        this.headers = headers;
    }

    public static ResponseBuilder status(int status) {
        return new ResponseBuilder(status);
    }

    public static ResponseBuilder status(Status status) {
        return status(status.getStatusCode());
    }

    public static ResponseBuilder ok() {
        return status(200);
    }

    public static ResponseBuilder ok(Object entity) {
        return ok().entity(entity);
    }

    public static ResponseBuilder ok(Object entity, String type) {
        return ok(entity).type(type);
    }

    public static ResponseBuilder noContent() {
        return status(204);
    }

    public static ResponseBuilder serverError() {
        return status(500);
    }

    public int getStatus() {
        return status;
    }

    public Object getEntity() {
        return entity;
    }

    public Map<String, String> headers() {
        return headers;
    }
}
