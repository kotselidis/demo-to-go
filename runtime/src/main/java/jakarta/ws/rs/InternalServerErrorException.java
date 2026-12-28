package jakarta.ws.rs;

public class InternalServerErrorException extends WebApplicationException {

    public InternalServerErrorException() {
        super(500);
    }

    public InternalServerErrorException(String message) {
        super(message, 500);
    }
}
