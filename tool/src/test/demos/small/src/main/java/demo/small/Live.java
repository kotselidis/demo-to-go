package demo.small;

import io.quarkus.websockets.next.OnOpen;
import io.quarkus.websockets.next.OnTextMessage;
import io.quarkus.websockets.next.WebSocket;
import jakarta.inject.Inject;

@WebSocket(path = "/live")
public class Live {

    @Inject
    Gpu gpu;

    @OnOpen
    public String open() {
        return "hello";
    }

    @OnTextMessage
    public String message(String from) {
        return from + " gives " + gpu.run(Integer.parseInt(from));
    }
}
