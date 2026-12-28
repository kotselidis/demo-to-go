package uk.ac.manchester.tornado.api;

import java.util.ArrayList;
import java.util.List;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import togo.web.Js;
import uk.ac.manchester.tornado.api.common.TornadoDevice;
import uk.ac.manchester.tornado.api.enums.ProfilerMode;
import uk.ac.manchester.tornado.api.exceptions.TornadoExecutionPlanException;
import uk.ac.manchester.tornado.api.exceptions.TornadoRuntimeException;

/** Runs graphs with WebGPU. execute() waits for the results, as on a server, and only the thread that calls it waits. */
public class TornadoExecutionPlan implements AutoCloseable {

    /** @param js what gpu.js knows about it */
    private record Graph(TaskGraph java, JSObject js) {
    }

    private final List<Graph> graphs = new ArrayList<>();
    private GridScheduler grids;
    private int chosen = -1; // or all of them
    private boolean measures, closed;
    private final StringBuilder log = new StringBuilder();

    public TornadoExecutionPlan(ImmutableTaskGraph... all) {
        for (var one : all) {
            graphs.add(new Graph(one.getTaskGraph(), describe(one.getTaskGraph())));
        }
    }

    private JSObject describe(TaskGraph graph) {
        var js = Js.object();
        Js.put(js, "name", graph.name);
        var in = Js.list();
        for (var o : graph.first) {
            if (!graph.every.contains(o)) {
                Js.add(in, input(o, false));
            }
        }
        for (var o : graph.every) {
            Js.add(in, input(o, true));
        }
        Js.put(js, "in", in);
        var out = Js.list();
        for (var o : graph.out) {
            Js.add(out, Memory.of(o));
        }
        Js.put(js, "out", out);
        var tasks = Js.list();
        for (var task : graph.tasks) {
            var arrays = Js.list();
            var numbers = Js.list();
            for (var given : task.given()) {
                if (given instanceof KernelContext) {
                    continue;
                }
                if (Memory.isNumber(given)) {
                    for (int word : Memory.words(given)) {
                        Js.add(numbers, word);
                    }
                } else {
                    Js.add(arrays, Memory.of(given));
                }
            }
            var t = Js.object();
            Js.put(t, "name", task.name());
            Js.put(t, "kernel", task.kernel());
            Js.put(t, "arrays", arrays);
            Js.put(t, "numbers", numbers);
            Js.add(tasks, t);
        }
        Js.put(js, "tasks", tasks);
        var from = map();
        graph.from.forEach((array, name) -> put(from, Memory.of(array), keeper(name, graph)));
        Js.put(js, "from", from);
        return js;
    }

    private JSObject keeper(String name, TaskGraph asks) {
        for (int i = graphs.size() - 1; i >= 0; i--) {
            if (name.isEmpty() || graphs.get(i).java.name.equals(name)) {
                return graphs.get(i).js;
            }
        }
        throw new TornadoRuntimeException(asks.name + " wants arrays from the graph " + name + ", which is not before it in this plan");
    }

    private static JSObject input(Object o, boolean every) {
        var in = Js.object();
        Js.put(in, "array", Memory.of(o));
        Js.put(in, "every", every);
        return in;
    }

    public TornadoExecutionPlan withGridScheduler(GridScheduler grids) {
        this.grids = grids;
        return this;
    }

    /** Only this graph runs from now on. */
    public TornadoExecutionPlan withGraph(int index) {
        if (index < 0 || index >= graphs.size()) {
            throw new TornadoRuntimeException("There is no graph " + index);
        }
        chosen = index;
        return this;
    }

    public TornadoExecutionPlan withAllGraphs() {
        chosen = -1;
        return this;
    }

    public TornadoExecutionPlan withProfiler(ProfilerMode mode) {
        measures = true;
        return this;
    }

    public TornadoExecutionPlan withoutProfiler() {
        measures = false;
        return this;
    }

    /** As in TornadoVM, the log of the profiler stays, and grows with the next measurement. */
    public TornadoExecutionPlan clearProfiles() {
        return this;
    }

    /** The browser has only one. */
    public TornadoExecutionPlan withDevice(TornadoDevice device) {
        return this;
    }

    public TornadoExecutionPlan withPreCompilation() {
        for (var graph : running()) {
            place(graph);
            run(() -> Js.await(prepare(graph.js)));
        }
        return this;
    }

    private List<Graph> running() {
        return chosen < 0 ? graphs : List.of(graphs.get(chosen));
    }

    /** The grids are read each time, because Java may change them. */
    private void place(Graph graph) {
        for (int i = 0; i < graph.java.tasks.size(); i++) {
            String task = graph.java.name + "." + graph.java.tasks.get(i).name();
            var grid = grids == null ? null : grids.get(task);
            if (grid == null) {
                throw new TornadoRuntimeException("The task " + task + " has no WorkerGrid");
            }
            long[] global = grid.getGlobalWork(), local = grid.getLocalWork() == null ? usual(global) : grid.getLocalWork(), offset = grid.getGlobalOffset();
            var t = Js.at(Js.get(graph.js, "tasks"), i);
            Js.put(t, "global", three(global));
            Js.put(t, "local", three(local));
            Js.put(t, "offset", three(offset));
        }
    }

    private static long[] usual(long[] global) {
        long[] local = {1, 1, 1};
        for (int axis = 0, most = global[1] > 1 ? 8 : 64; axis < 2; axis++) {
            while (local[axis] < most && global[axis] % (local[axis] * 2) == 0) {
                local[axis] *= 2;
            }
        }
        return local;
    }

    private static JSObject three(long[] all) {
        var list = Js.list();
        for (int i = 0; i < 3; i++) {
            Js.add(list, i < all.length ? (double) all[i] : 0);
        }
        return list;
    }

    public TornadoExecutionResult execute() {
        if (closed) {
            throw new TornadoRuntimeException("This plan is closed");
        }
        long[] sum = {0, 0};
        long begin = System.nanoTime();
        for (var graph : running()) {
            place(graph);
            run(() -> {
                var times = Js.await(start(graph.js, measures));
                if (measures) {
                    sum[0] += note(graph.java, times);
                }
            });
        }
        sum[1] = System.nanoTime() - begin;
        return new TornadoExecutionResult(this, new TornadoProfilerResult(sum[0], sum[1], log.toString()));
    }

    private static void run(Runnable work) {
        try {
            work.run();
        } catch (Js.Broken e) {
            throw new TornadoRuntimeException(e.getMessage(), e);
        }
    }

    /** Writes the times down as TornadoVM's profiler does. */
    private long note(TaskGraph graph, JSObject times) {
        if (Js.length(times) == 0) {
            return 0; // this browser does not measure
        }
        long sum = 0;
        var tasks = new StringBuilder();
        for (int i = 0; i < graph.tasks.size(); i++) {
            long time = (long) Js.numberAt(times, i);
            sum += time;
            tasks.append(",\n        \"").append(graph.name).append('.').append(graph.tasks.get(i).name()).append("\": {\n            \"BACKEND\": \"WEBGPU\",\n            \"METHOD\": \"").append(graph.tasks.get(i).kernel())
                    .append("\",\n            \"TASK_KERNEL_TIME\": \"").append(time).append("\"\n        }");
        }
        log.append("{\n    \"").append(graph.name).append("\": {\n        \"TOTAL_KERNEL_TIME\": \"").append(sum).append('"').append(tasks).append("\n    }\n}\n");
        return sum;
    }

    void fetch(Object... objects) {
        var graph = running().getLast();
        var arrays = Js.list();
        for (var o : objects) {
            Js.add(arrays, Memory.of(o));
        }
        run(() -> Js.await(fetch(graph.js, arrays)));
    }

    public TornadoExecutionPlan freeDeviceMemory() {
        graphs.forEach(g -> free(g.js));
        return this;
    }

    @Override
    public void close() throws TornadoExecutionPlanException {
        if (!closed) {
            freeDeviceMemory();
            closed = true;
        }
    }

    public static TornadoDevice getDefaultDevice() {
        return new TornadoDevice();
    }

    public static TornadoDevice getDevice(int driver, int device) {
        if (driver != 0 || device != 0) {
            throw new TornadoRuntimeException("The browser has only the device 0:0");
        }
        return getDefaultDevice();
    }

    @JSBody(params = {"graph", "measure"}, script = "return togo.gpu.run(graph, measure);")
    private static native JSObject start(JSObject graph, boolean measure);

    @JSBody(params = "graph", script = "return togo.gpu.prepare(graph);")
    private static native JSObject prepare(JSObject graph);

    @JSBody(params = {"graph", "arrays"}, script = "return togo.gpu.fetch(graph, arrays);")
    private static native JSObject fetch(JSObject graph, JSObject arrays);

    @JSBody(params = "graph", script = "togo.gpu.free(graph);")
    private static native void free(JSObject graph);

    @JSBody(script = "return new Map();")
    private static native JSObject map();

    @JSBody(params = {"map", "key", "value"}, script = "map.set(key, value);")
    private static native void put(JSObject map, JSObject key, JSObject value);
}
