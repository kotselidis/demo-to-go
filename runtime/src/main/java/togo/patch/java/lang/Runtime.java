package togo.patch.java.lang;

import io.quarkus.runtime.Quarkus;

public final class Runtime {

    /** A page cannot end itself. Whoever calls this goes no further. */
    public static void halt(java.lang.Runtime runtime, int status) {
        Quarkus.waitForExit();
    }

    public static int availableProcessors(java.lang.Runtime runtime) {
        return 1; // all threads of Java share one
    }

    public static final class Version {

        /** Whoever asks for the Java gets the one that the demo is written for. */
        public static java.lang.String toString(java.lang.Runtime.Version version) {
            return java.lang.String.valueOf(version.feature());
        }
    }
}
