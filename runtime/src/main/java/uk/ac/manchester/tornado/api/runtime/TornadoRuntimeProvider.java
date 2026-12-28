package uk.ac.manchester.tornado.api.runtime;

import uk.ac.manchester.tornado.api.TornadoRuntime;

public final class TornadoRuntimeProvider {

    private TornadoRuntimeProvider() {
    }

    public static TornadoRuntime getTornadoRuntime() {
        return new TornadoRuntime();
    }
}
