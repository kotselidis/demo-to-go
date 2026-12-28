package demo.stubborn;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import java.io.IOException;
import java.math.BigDecimal;
import tools.jackson.databind.ObjectMapper;

/** Nothing of this can go into the browser as it is, and the tool has to say so. */
@QuarkusMain
@Path("/api")
public class Main {

    record Price(String what, BigDecimal euros) {
    }

    public static void main(String[] args) {
        Quarkus.run(args);
    }

    @GET
    @Path("/program")
    public long program() throws IOException {
        return new ProcessBuilder("ls").start().pid();
    }

    @GET
    @Path("/price")
    public String price() {
        return new ObjectMapper().readValue("{}", Price.class).what();
    }
}
