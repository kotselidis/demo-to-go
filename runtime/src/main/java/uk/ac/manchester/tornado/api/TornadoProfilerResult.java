package uk.ac.manchester.tornado.api;

/** What was measured. Times are in ns, and 0 without a profiler. */
public class TornadoProfilerResult {

    private final long kernels, total;
    private final String log;

    TornadoProfilerResult(long kernels, long total, String log) {
        this.kernels = kernels;
        this.total = total;
        this.log = log;
    }

    public long getDeviceKernelTime() {
        return kernels;
    }

    public long getTotalTime() {
        return total;
    }

    public String getProfileLog() {
        return log;
    }
}
