package jakarta.ws.rs;

public class ForbiddenException extends WebApplicationException {

    public ForbiddenException() {
        super(403);
    }

    public ForbiddenException(String message) {
        super(message, 403);
    }
}
