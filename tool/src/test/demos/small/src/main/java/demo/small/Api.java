package demo.small;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.util.List;
import java.util.Map;

@Path("/api")
public class Api {

    public record Order(String name, int[][] places, List<Order> parts) {
    }

    public record Answer(long sum, Map<String, Object> more) {
    }

    @Inject
    Gpu gpu;

    @GET
    @Path("/sum/{from}")
    public Answer sum(@PathParam("from") int from, @QueryParam("name") String name) {
        return new Answer(gpu.run(from), Map.of("name", name));
    }

    @POST
    @Path("/order")
    public Order order(Order order) {
        return new Order(order.name().toUpperCase(), order.places(), order.parts() == null ? List.of(order) : order.parts());
    }
}
