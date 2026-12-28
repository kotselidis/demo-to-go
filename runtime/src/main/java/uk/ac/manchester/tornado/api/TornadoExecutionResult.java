package uk.ac.manchester.tornado.api;

public class TornadoExecutionResult {

    private final TornadoExecutionPlan plan;
    private final TornadoProfilerResult measured;

    TornadoExecutionResult(TornadoExecutionPlan plan, TornadoProfilerResult measured) {
        this.plan = plan;
        this.measured = measured;
    }

    public TornadoProfilerResult getProfilerResult() {
        return measured;
    }

    /** Fetches arrays that the graph does not fetch by itself. */
    public TornadoExecutionResult transferToHost(Object... objects) {
        plan.fetch(objects);
        return this;
    }

    public boolean isReady() {
        return true;
    }
}
