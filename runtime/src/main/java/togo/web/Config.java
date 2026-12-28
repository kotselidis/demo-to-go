package togo.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Properties;
import org.jboss.logging.Logger.Level;

/** What is in application.properties. */
public final class Config {

    private static final Properties ALL = new Properties();

    private Config() {
    }

    public static void load() {
        try (InputStream in = Resources.open("application.properties")) {
            if (in != null) {
                ALL.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return null if nobody says it */
    static String find(String name) {
        String value = togo.patch.java.lang.System.getProperty(name);
        value = value != null ? value : ALL.getProperty("%prod." + name, ALL.getProperty(name));
        return value == null ? null : fill(value.strip());
    }

    /** Puts values in the place of ${NAME:otherwise}. */
    static String fill(String value) {
        int from = value.indexOf("${");
        if (from < 0) {
            return value;
        }
        int depth = 1, to = from + 2;
        for (; to < value.length() && depth > 0; to++) {
            if (value.startsWith("${", to)) {
                depth++;
            } else if (value.charAt(to) == '}') {
                depth--;
            }
        }
        String inner = value.substring(from + 2, to - 1);
        int colon = inner.indexOf(':');
        String name = colon < 0 ? inner : inner.substring(0, colon), found = find(name);
        if (found == null) {
            if (colon < 0) {
                throw new NoSuchElementException("Nothing says what ${" + name + "} is");
            }
            found = fill(inner.substring(colon + 1));
        }
        return value.substring(0, from) + found + fill(value.substring(to));
    }

    /** @param otherwise the default, or null */
    public static String text(String name, String otherwise) {
        String value = find(name);
        if (value == null || value.isEmpty()) {
            value = otherwise == null ? null : fill(otherwise);
        }
        if (value == null) {
            throw new NoSuchElementException("The config property " + name + " is required but it could not be found");
        }
        return value;
    }

    public static Optional<String> perhaps(String name) {
        String value = find(name);
        return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
    }

    public static boolean yes(String text) {
        return switch (text.toLowerCase()) {
            case "true", "yes", "y", "on", "1" -> true;
            default -> false;
        };
    }

    /** From when on a logger writes. */
    public static Level level(String name) {
        for (String of = name;; of = of.contains(".") ? of.substring(0, of.lastIndexOf('.')) : "") {
            String value = of.isEmpty() ? find("quarkus.log.level") : Optional.ofNullable(find("quarkus.log.category.\"" + of + "\".level")).orElse(find("quarkus.log.category." + of + ".level"));
            if (value != null) {
                return switch (value.toUpperCase()) {
                    case "OFF" -> Level.FATAL;
                    case "SEVERE" -> Level.ERROR;
                    case "WARNING" -> Level.WARN;
                    case "FINE", "CONFIG" -> Level.DEBUG;
                    case "ALL", "FINER", "FINEST" -> Level.TRACE;
                    default -> Level.valueOf(value.toUpperCase());
                };
            }
            if (of.isEmpty()) {
                return Level.INFO;
            }
        }
    }
}
