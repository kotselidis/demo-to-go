package togo.patch.java.lang;

import java.time.Duration;
import togo.java.lang.Thread_Builder_OfPlatform;
import togo.java.lang.Thread_Builder_OfVirtual;

public final class Thread {

    public static Thread_Builder_OfPlatform ofPlatform() {
        return new Thread_Builder_OfPlatform();
    }

    public static Thread_Builder_OfVirtual ofVirtual() {
        return new Thread_Builder_OfVirtual();
    }

    public static java.lang.Thread startVirtualThread(Runnable work) {
        return ofVirtual().start(work);
    }

    public static void sleep(Duration time) throws InterruptedException {
        java.lang.Thread.sleep(time.toMillis());
    }

    /** Threads of the browser only take turns when one waits. */
    public static void onSpinWait() {
        java.lang.Thread.yield();
    }

    public static boolean isVirtual(java.lang.Thread thread) {
        return false;
    }

    public static long threadId(java.lang.Thread thread) {
        return thread.getId();
    }
}
