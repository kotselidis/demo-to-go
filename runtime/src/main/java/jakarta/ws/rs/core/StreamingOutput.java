package jakarta.ws.rs.core;

import java.io.IOException;
import java.io.OutputStream;

@FunctionalInterface
public interface StreamingOutput {

    void write(OutputStream to) throws IOException;
}
