package uk.ac.manchester.tornado.api;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Which grid belongs to which task, by names such as "graph.task". */
public class GridScheduler {

    private final Map<String, WorkerGrid> grids = new HashMap<>();

    public GridScheduler() {
    }

    public GridScheduler(String task, WorkerGrid grid) {
        addWorkerGrid(task, grid);
    }

    public void addWorkerGrid(String task, WorkerGrid grid) {
        grids.put(task, grid);
    }

    public WorkerGrid get(String task) {
        return grids.get(task);
    }

    public boolean contains(String graph, String task) {
        return grids.containsKey(graph + "." + task);
    }

    public Set<String> keySet() {
        return grids.keySet();
    }
}
