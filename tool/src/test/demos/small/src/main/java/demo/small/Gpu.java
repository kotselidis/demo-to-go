package demo.small;

import jakarta.inject.Singleton;
import uk.ac.manchester.tornado.api.GridScheduler;
import uk.ac.manchester.tornado.api.KernelContext;
import uk.ac.manchester.tornado.api.TaskGraph;
import uk.ac.manchester.tornado.api.TornadoExecutionPlan;
import uk.ac.manchester.tornado.api.WorkerGrid1D;
import uk.ac.manchester.tornado.api.enums.DataTransferMode;
import uk.ac.manchester.tornado.api.types.arrays.IntArray;

/** Two kernels, one after the other: the second one needs what the first one made. */
@Singleton
public class Gpu {

    static final int MANY = 1000;

    private final IntArray numbers = new IntArray(MANY), squares = new IntArray(MANY), sums = new IntArray(MANY);
    private TornadoExecutionPlan plan;

    static void square(KernelContext ctx, IntArray numbers, IntArray squares, int total) {
        int id = ctx.globalIdx;
        if (id < total) {
            squares.set(id, numbers.get(id) * numbers.get(id));
        }
    }

    static void square(KernelContext ctx, IntArray squares, IntArray sums, int more, int total) {
        int id = ctx.globalIdx;
        if (id < total) {
            sums.set(id, squares.get(id) + squares.get(total - 1 - id) + more);
        }
    }

    private static WorkerGrid1D grid() {
        var grid = new WorkerGrid1D(1024);
        grid.setLocalWork(64, 1, 1);
        return grid;
    }

    /** @return the sum of all that the card says */
    synchronized long run(int from) {
        if (plan == null) {
            var context = new KernelContext();
            var graph = new TaskGraph("small")
                    .transferToDevice(DataTransferMode.EVERY_EXECUTION, numbers)
                    .task("first", Gpu::square, context, numbers, squares, MANY)
                    .task("second", Gpu::square, context, squares, sums, 7, MANY)
                    .transferToHost(DataTransferMode.EVERY_EXECUTION, sums);
            var grids = new GridScheduler();
            grids.addWorkerGrid("small.first", grid());
            grids.addWorkerGrid("small.second", grid());
            plan = new TornadoExecutionPlan(graph.snapshot()).withGridScheduler(grids);
        }
        for (int i = 0; i < MANY; i++) {
            numbers.set(i, from + i);
        }
        plan.execute();
        long all = 0;
        for (int i = 0; i < MANY; i++) {
            all += sums.get(i);
        }
        return all;
    }
}
