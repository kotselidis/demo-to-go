package togo;

/** Something about a demo that does not work in the browser as it is. @param kind how bad it is @param where such as demo.baby.Voice.make @param place such as Voice.java:43 */
public record Problem(Kind kind, String where, String place, String text) implements Comparable<Problem> {

    public enum Kind {
        /** Somebody has to change it, or leave it out. */
        CHANGE,
        /** It works, but may surprise. */
        NOTE
    }

    @Override
    public int compareTo(Problem o) {
        int c = kind.compareTo(o.kind);
        c = c != 0 ? c : where.compareTo(o.where);
        return c != 0 ? c : text.compareTo(o.text);
    }

    /** For people who have done something wrong, or whose demo is something else than the tool expects. */
    public static final class Stop extends RuntimeException {
        public Stop(String message) {
            super(message);
        }
    }
}
