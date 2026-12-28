package uk.ac.manchester.tornado.api;

/** A graph that does not change any more. */
public class ImmutableTaskGraph {

    private final TaskGraph graph;

    ImmutableTaskGraph(TaskGraph graph) {
        this.graph = graph;
    }

    public TaskGraph getTaskGraph() {
        return graph;
    }
}
