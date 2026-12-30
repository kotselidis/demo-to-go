package togo.patch.java.lang;

import java.io.InputStream;
import java.net.URL;
import togo.web.Resources;

public final class ClassLoader {

    /** Files beside the classes are files of the site. */
    public static InputStream getResourceAsStream(java.lang.ClassLoader from, String name) {
        return Resources.open(name);
    }

    public static URL getResource(java.lang.ClassLoader from, String name) {
        return Resources.where(name);
    }

    public static InputStream getSystemResourceAsStream(String name) {
        return Resources.open(name);
    }
}
