package uk.ac.manchester.tornado.api;

import org.teavm.jso.JSBody;

public final class TornadoTargetDevice {

    @JSBody(script = "return togo.gpu.name;")
    private static native String name();

    /** As much as a browser tells, such as "apple metal-3". */
    public String getDeviceName() {
        return name();
    }
}
