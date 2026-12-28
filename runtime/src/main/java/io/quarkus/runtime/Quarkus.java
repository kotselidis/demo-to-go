package io.quarkus.runtime;

import togo.web.Server;

public final class Quarkus {

    private Quarkus() {
    }

    /** Starts the demo, and stays as long as the page. */
    public static void run(String... args) {
        Server.start();
        waitForExit();
    }

    public static synchronized void waitForExit() {
        try {
            while (true) {
                Quarkus.class.wait();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void asyncExit(int status) {
        Server.end();
    }

    public static void asyncExit() {
        asyncExit(0);
    }
}
