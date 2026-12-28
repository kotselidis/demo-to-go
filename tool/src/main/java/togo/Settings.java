package togo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What togo.txt of a converted demo says, line by line:
 * <pre>
 * main: demo.baby.Main
 * leave out demo.baby.Voice: The narrator is silent here.
 * note: The page does not say how busy the graphics card is.
 * file data/stars.bin: https://example.org/stars.bin
 * </pre>
 *
 * @param leftOut classes or methods that nobody needs in the browser, and what the visitor reads about it
 * @param notes for the visitor
 * @param files of the site that are too large for the demo itself, and where they come from: an address, or a file on this computer
 */
public record Settings(String main, Map<String, String> leftOut, List<String> notes, Map<String, String> files) {

    public static final String FILE = "togo.txt";

    public static Settings none() {
        return new Settings(null, new LinkedHashMap<>(), new ArrayList<>(), new LinkedHashMap<>());
    }

    public static Settings read(Path file) {
        String main = null;
        var out = new LinkedHashMap<String, String>();
        var notes = new ArrayList<String>();
        var files = new LinkedHashMap<String, String>();
        try {
            for (String raw : Files.exists(file) ? Files.readAllLines(file) : List.<String>of()) {
                String line = raw.strip();
                int colon = line.indexOf(':');
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String what = colon < 0 ? line : line.substring(0, colon).strip(), text = colon < 0 ? "" : line.substring(colon + 1).strip();
                if (text.isEmpty()) {
                    throw new Problem.Stop(file + ": there is nothing after \"" + what + "\"");
                }
                if (what.equals("main")) {
                    main = text;
                } else if (what.equals("note")) {
                    notes.add(text);
                } else if (what.startsWith("leave out ")) {
                    out.put(what.substring(10).strip(), text);
                } else if (what.startsWith("file ")) {
                    files.put(what.substring(5).strip(), text);
                } else {
                    throw new Problem.Stop(file + ": what is \"" + what + "\"? There is main, note, file, and leave out");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new Settings(main, out, notes, files);
    }

    public Settings with(Settings more) {
        var out = new LinkedHashMap<>(leftOut);
        out.putAll(more.leftOut);
        var all = new ArrayList<>(notes);
        all.addAll(more.notes);
        var from = new LinkedHashMap<>(files);
        from.putAll(more.files);
        return new Settings(more.main != null ? more.main : main, out, all, from);
    }

    public void write(Path file) throws IOException {
        var text = new StringBuilder("# What the browser version of this demo does differently. Visitors can read it on the page.\n");
        if (main != null) {
            text.append("main: ").append(main).append('\n');
        }
        leftOut.forEach((k, v) -> text.append("leave out ").append(k).append(": ").append(v).append('\n'));
        notes.forEach(n -> text.append("note: ").append(n).append('\n'));
        files.forEach((k, v) -> text.append("file ").append(k).append(": ").append(v).append('\n'));
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    /** @return the class or method that was left out and that this place belongs to, or null */
    public String covers(String where) {
        return leftOut.keySet().stream().filter(o -> where.equals(o) || where.startsWith(o + ".")).findFirst().orElse(null);
    }

    public List<String> forVisitors() {
        var all = new ArrayList<String>();
        leftOut.values().stream().distinct().forEach(all::add);
        notes.stream().filter(n -> !all.contains(n)).forEach(all::add);
        return all;
    }
}
