package demo.baby;

import jakarta.inject.Singleton;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

/** The narrator's network does not run in the browser. The page takes this answer as it does when his voice cannot be downloaded: one can read along. */
@Singleton
@Path("/api/say")
public class Voice {

    @POST
    @Consumes("text/plain")
    public Response say(String text) {
        return Response.status(503).build();
    }
}
