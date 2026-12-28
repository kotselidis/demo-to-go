package togo.patch.java.lang;

public final class Boolean {

    public static boolean getBoolean(String name) {
        return "true".equalsIgnoreCase(System.getProperty(name));
    }
}
