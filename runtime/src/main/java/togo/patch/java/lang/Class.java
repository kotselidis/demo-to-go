package togo.patch.java.lang;

import java.io.InputStream;
import java.net.URL;
import togo.web.Resources;

public final class Class {

    /** Files beside the classes are files of the site. */
    public static InputStream getResourceAsStream(java.lang.Class<?> from, String name) {
        return Resources.open(name.startsWith("/") ? name.substring(1) : package_(from) + name);
    }

    /** @return where the file is in the site, or null if there is none */
    public static URL getResource(java.lang.Class<?> from, String name) {
        return Resources.where(name.startsWith("/") ? name.substring(1) : package_(from) + name);
    }

    private static String package_(java.lang.Class<?> from) {
        String name = from.getName();
        return name.substring(0, name.lastIndexOf('.') + 1).replace('.', '/');
    }
}
