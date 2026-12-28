package uk.ac.manchester.tornado.api;

/** What a kernel knows about its thread. Only the graphics card fills it in, so here it is empty. */
public class KernelContext {

    public final Integer globalIdx = 0;
    public final Integer globalIdy = 0;
    public final Integer globalIdz = 0;
}
