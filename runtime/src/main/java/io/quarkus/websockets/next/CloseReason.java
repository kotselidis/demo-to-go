package io.quarkus.websockets.next;

public final class CloseReason {

    public static final CloseReason NORMAL = new CloseReason(1000), INTERNAL_SERVER_ERROR = new CloseReason(1011);

    private final int code;
    private final String message;

    public CloseReason(int code) {
        this(code, null);
    }

    public CloseReason(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
