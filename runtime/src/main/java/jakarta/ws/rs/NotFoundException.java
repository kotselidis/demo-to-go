package jakarta.ws.rs;

public class NotFoundException extends WebApplicationException {

    public NotFoundException() {
        super(404);
    }

    public NotFoundException(String message) {
        super(message, 404);
    }
}
