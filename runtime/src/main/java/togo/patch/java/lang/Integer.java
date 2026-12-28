package togo.patch.java.lang;

public final class Integer {

    public static java.lang.Integer getInteger(String name) {
        return getInteger(name, null);
    }

    public static java.lang.Integer getInteger(String name, int otherwise) {
        var found = getInteger(name, null);
        return found == null ? otherwise : found;
    }

    public static java.lang.Integer getInteger(String name, java.lang.Integer otherwise) {
        try {
            return java.lang.Integer.decode(System.getProperty(name, ""));
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }
}
