package jakarta.ws.rs;

public class ServiceUnavailableException extends WebApplicationException {

    public ServiceUnavailableException() {
        super(503);
    }

    public ServiceUnavailableException(String message) {
        super(message, 503);
    }
}
