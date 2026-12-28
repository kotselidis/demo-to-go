package togo.patch.java.lang;

import io.quarkus.runtime.Quarkus;
import java.util.HashMap;
import java.util.Map;
import togo.web.Js;

public final class System {

    private static final Map<String, String> SET = new HashMap<>(Map.of("os.name", "Browser", "os.arch", "wasm", "user.home", "/home", "user.dir", "/", "java.io.tmpdir", "/tmp", "line.separator", "\n", "file.separator", "/", "path.separator", ":", "java.version", "25"));

    public static Map<String, String> getenv() {
        return Map.of();
    }

    public static String getenv(String name) {
        return null;
    }

    public static String getProperty(String name) {
        return SET.get(name);
    }

    public static String getProperty(String name, String otherwise) {
        return SET.getOrDefault(name, otherwise);
    }

    public static String setProperty(String name, String value) {
        return SET.put(name, value);
    }

    public static String clearProperty(String name) {
        return SET.remove(name);
    }

    public static String lineSeparator() {
        return "\n";
    }

    /** A page cannot end itself. Whoever calls this goes no further, and the visitor learns when something was wrong. */
    public static void exit(int status) {
        if (status != 0) {
            Js.trouble("The demo ended itself, with " + status);
        }
        Quarkus.waitForExit();
    }
}
