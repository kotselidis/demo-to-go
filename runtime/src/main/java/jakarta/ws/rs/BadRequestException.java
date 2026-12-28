package jakarta.ws.rs;

public class BadRequestException extends WebApplicationException {

    public BadRequestException() {
        super(400);
    }

    public BadRequestException(String message) {
        super(message, 400);
    }
}
