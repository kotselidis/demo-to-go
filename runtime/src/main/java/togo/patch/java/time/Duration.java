package togo.patch.java.time;

public final class Duration {

    public static long toSeconds(java.time.Duration d) {
        return d.getSeconds();
    }

    public static long toDaysPart(java.time.Duration d) {
        return d.getSeconds() / 86400;
    }

    public static int toHoursPart(java.time.Duration d) {
        return (int) (d.toHours() % 24);
    }

    public static int toMinutesPart(java.time.Duration d) {
        return (int) (d.toMinutes() % 60);
    }

    public static int toSecondsPart(java.time.Duration d) {
        return (int) (d.getSeconds() % 60);
    }

    public static int toMillisPart(java.time.Duration d) {
        return d.getNano() / 1_000_000;
    }
}
