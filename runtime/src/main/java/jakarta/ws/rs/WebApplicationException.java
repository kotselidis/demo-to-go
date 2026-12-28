package jakarta.ws.rs;

import jakarta.ws.rs.core.Response;

public class WebApplicationException extends RuntimeException {

    private final Response response;

    public WebApplicationException() {
        this(500);
    }

    public WebApplicationException(int status) {
        this("HTTP " + status, status);
    }

    public WebApplicationException(String message) {
        this(message, 500);
    }

    public WebApplicationException(String message, int status) {
        this(message, Response.status(status).build());
    }

    public WebApplicationException(Response.Status status) {
        this(status.getStatusCode());
    }

    public WebApplicationException(Response response) {
        this("HTTP " + response.getStatus(), response);
    }

    public WebApplicationException(String message, Response response) {
        super(message);
        this.response = response;
    }

    public Response getResponse() {
        return response;
    }
}
