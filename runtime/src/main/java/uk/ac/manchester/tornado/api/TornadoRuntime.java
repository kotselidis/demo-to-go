package uk.ac.manchester.tornado.api;

import uk.ac.manchester.tornado.api.common.TornadoDevice;

public final class TornadoRuntime {

    public TornadoDevice getDefaultDevice() {
        return TornadoExecutionPlan.getDefaultDevice();
    }
}
