package uk.ac.manchester.tornado.api.common;

import uk.ac.manchester.tornado.api.TornadoTargetDevice;
import uk.ac.manchester.tornado.api.enums.TornadoVMBackendType;

/** The visitor's graphics card. */
public final class TornadoDevice {

    public TornadoTargetDevice getPhysicalDevice() {
        return new TornadoTargetDevice();
    }

    public TornadoVMBackendType getTornadoVMBackend() {
        return TornadoVMBackendType.WEBGPU;
    }

    public String getDeviceName() {
        return getPhysicalDevice().getDeviceName();
    }
}
