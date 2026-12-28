package org.jboss.logging;

import org.teavm.jso.JSBody;
import togo.web.Config;

/** Writes to the console of the browser. */
public final class Logger {

    public enum Level {
        FATAL, ERROR, WARN, INFO, DEBUG, TRACE
    }

    private final String name;

    private Logger(String name) {
        this.name = name;
    }

    public static Logger getLogger(String name) {
        return new Logger(name);
    }

    public static Logger getLogger(Class<?> of) {
        return new Logger(of.getName());
    }

    public boolean isEnabled(Level level) {
        return level.ordinal() <= Config.level(name).ordinal();
    }

    public boolean isDebugEnabled() {
        return isEnabled(Level.DEBUG);
    }

    public boolean isTraceEnabled() {
        return isEnabled(Level.TRACE);
    }

    private void write(Level level, Object text, Throwable why) {
        if (isEnabled(level)) {
            var all = new StringBuilder(name).append(": ").append(text);
            for (var e = why; e != null; e = e.getCause()) {
                all.append("\n  ").append(e);
            }
            console(level.ordinal(), all.toString());
            if (why != null) {
                why.printStackTrace();
            }
        }
    }

    @JSBody(params = {"level", "text"}, script = "console[level < 2 ? 'error' : level === 2 ? 'warn' : level === 3 ? 'info' : 'debug'](text);")
    private static native void console(int level, String text);

    public void trace(Object text) {
        write(Level.TRACE, text, null);
    }

    public void trace(Object text, Throwable why) {
        write(Level.TRACE, text, why);
    }

    public void tracef(String text, Object... values) {
        if (isEnabled(Level.TRACE)) {
            write(Level.TRACE, String.format(text, values), null);
        }
    }

    public void tracef(String text, Object a) {
        tracef(text, new Object[] {a});
    }

    public void tracef(String text, Object a, Object b) {
        tracef(text, new Object[] {a, b});
    }

    public void tracef(String text, Object a, Object b, Object c) {
        tracef(text, new Object[] {a, b, c});
    }

    public void tracef(Throwable why, String text, Object... values) {
        write(Level.TRACE, String.format(text, values), why);
    }

    public void debug(Object text) {
        write(Level.DEBUG, text, null);
    }

    public void debug(Object text, Throwable why) {
        write(Level.DEBUG, text, why);
    }

    public void debugf(String text, Object... values) {
        if (isEnabled(Level.DEBUG)) {
            write(Level.DEBUG, String.format(text, values), null);
        }
    }

    public void debugf(String text, Object a) {
        debugf(text, new Object[] {a});
    }

    public void debugf(String text, Object a, Object b) {
        debugf(text, new Object[] {a, b});
    }

    public void debugf(String text, Object a, Object b, Object c) {
        debugf(text, new Object[] {a, b, c});
    }

    public void debugf(Throwable why, String text, Object... values) {
        write(Level.DEBUG, String.format(text, values), why);
    }

    public void info(Object text) {
        write(Level.INFO, text, null);
    }

    public void info(Object text, Throwable why) {
        write(Level.INFO, text, why);
    }

    public void infof(String text, Object... values) {
        if (isEnabled(Level.INFO)) {
            write(Level.INFO, String.format(text, values), null);
        }
    }

    public void infof(String text, Object a) {
        infof(text, new Object[] {a});
    }

    public void infof(String text, Object a, Object b) {
        infof(text, new Object[] {a, b});
    }

    public void infof(String text, Object a, Object b, Object c) {
        infof(text, new Object[] {a, b, c});
    }

    public void infof(Throwable why, String text, Object... values) {
        write(Level.INFO, String.format(text, values), why);
    }

    public void warn(Object text) {
        write(Level.WARN, text, null);
    }

    public void warn(Object text, Throwable why) {
        write(Level.WARN, text, why);
    }

    public void warnf(String text, Object... values) {
        if (isEnabled(Level.WARN)) {
            write(Level.WARN, String.format(text, values), null);
        }
    }

    public void warnf(String text, Object a) {
        warnf(text, new Object[] {a});
    }

    public void warnf(String text, Object a, Object b) {
        warnf(text, new Object[] {a, b});
    }

    public void warnf(String text, Object a, Object b, Object c) {
        warnf(text, new Object[] {a, b, c});
    }

    public void warnf(Throwable why, String text, Object... values) {
        write(Level.WARN, String.format(text, values), why);
    }

    public void error(Object text) {
        write(Level.ERROR, text, null);
    }

    public void error(Object text, Throwable why) {
        write(Level.ERROR, text, why);
    }

    public void errorf(String text, Object... values) {
        if (isEnabled(Level.ERROR)) {
            write(Level.ERROR, String.format(text, values), null);
        }
    }

    public void errorf(String text, Object a) {
        errorf(text, new Object[] {a});
    }

    public void errorf(String text, Object a, Object b) {
        errorf(text, new Object[] {a, b});
    }

    public void errorf(String text, Object a, Object b, Object c) {
        errorf(text, new Object[] {a, b, c});
    }

    public void errorf(Throwable why, String text, Object... values) {
        write(Level.ERROR, String.format(text, values), why);
    }

    public void fatal(Object text) {
        write(Level.FATAL, text, null);
    }

    public void fatal(Object text, Throwable why) {
        write(Level.FATAL, text, why);
    }

    public void fatalf(String text, Object... values) {
        if (isEnabled(Level.FATAL)) {
            write(Level.FATAL, String.format(text, values), null);
        }
    }

    public void fatalf(String text, Object a) {
        fatalf(text, new Object[] {a});
    }

    public void fatalf(String text, Object a, Object b) {
        fatalf(text, new Object[] {a, b});
    }

    public void fatalf(String text, Object a, Object b, Object c) {
        fatalf(text, new Object[] {a, b, c});
    }

    public void fatalf(Throwable why, String text, Object... values) {
        write(Level.FATAL, String.format(text, values), why);
    }
}
