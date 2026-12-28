package togo.web;

/** Something that this demo can only do with a server. */
public final class NotInBrowser extends UnsupportedOperationException {

    private NotInBrowser(String message) {
        super(message);
    }

    /** The tool puts this in the place of a method that cannot run here. @param method such as demo.baby.Voice.make @param why what it needs */
    public static NotInBrowser because(String method, String why) {
        return new NotInBrowser(method + " does not run in the browser: " + why);
    }
}
