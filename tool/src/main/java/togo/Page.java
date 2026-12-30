package togo;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The page of the demo, and what it needs to talk to Java in the browser. */
final class Page {

    static final String FOLDER = "META-INF/resources";
    private static final List<String> TEXTS = List.of(".html", ".htm", ".css", ".js", ".mjs");

    private final Path classes, page;
    private final List<Wiring.Answer> answers;
    private final List<String> missing;

    Page(Path classes, List<Wiring.Answer> answers, List<String> missing) {
        this.classes = classes;
        this.page = classes.resolve(FOLDER);
        this.answers = answers;
        this.missing = missing;
    }

    private static List<Path> files(Path folder) {
        try (var all = Files.walk(folder)) {
            return all.filter(Files::isRegularFile).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean text(Path file) {
        return TEXTS.stream().anyMatch(file.toString()::endsWith);
    }

    private static final Pattern STREAM = Pattern.compile("new\\s+(EventSource|XMLHttpRequest|WebTransport)\\b|navigator\\.(sendBeacon|serviceWorker)");

    /** What of the page does not reach Java. */
    List<Problem> look() throws IOException {
        var problems = new ArrayList<Problem>();
        if (!Files.exists(page.resolve("index.html"))) {
            problems.add(new Problem(Problem.Kind.CHANGE, "index.html", FOLDER, "The page has no index.html. If Java writes it, it has to become a file"));
        }
        for (var file : files(page)) {
            if (!text(file) || file.toString().endsWith(".min.js")) {
                continue;
            }
            String name = page.relativize(file).toString();
            var lines = Files.readString(file).split("\n");
            for (int n = 0; n < lines.length; n++) {
                String line = lines[n];
                var stream = STREAM.matcher(line);
                if (stream.find()) {
                    problems.add(new Problem(Problem.Kind.CHANGE, name, name + ":" + (n + 1), stream.group().replaceAll("new\\s+", "") + " does not reach the demo's Java. WebSocket and fetch do"));
                }
                for (var a : answers) {
                    String begin = a.text().replaceAll("\\{.*", "").replaceAll("/$", "");
                    if (begin.length() > 1 && Pattern.compile("(?:src|href|action|poster)\\s*=\\s*[\"'`]?/?" + Pattern.quote(begin.substring(1)) + "|url\\([\"']?/?" + Pattern.quote(begin.substring(1))).matcher(line).find()) {
                        problems.add(new Problem(Problem.Kind.CHANGE, name, name + ":" + (n + 1), "The page asks for " + a.text() + " with an element. Only fetch and WebSocket reach the demo's Java"));
                    }
                }
            }
        }
        return problems;
    }

    /** Writes the whole site. */
    void write(Path to, List<Kernels.Made> kernels, Path js) throws IOException {
        for (var file : files(page)) {
            var target = to.resolve(page.relativize(file).toString());
            Files.createDirectories(target.getParent());
            if (text(file)) {
                Files.writeString(target, links(Files.readString(file), page.relativize(file)));
            } else {
                Files.copy(file, target);
            }
        }
        var own = to.resolve("togo");
        if (Files.exists(own)) {
            throw new Problem.Stop("The page has a folder togo, and demo-to-go needs this name");
        }
        Files.createDirectories(own);
        var setup = new StringBuilder("{\"kernels\":{");
        String comma = "";
        for (var k : kernels) {
            Kernels.write(own.resolve("kernels").resolve(k.kernel().name() + ".wgsl"), k.wgsl());
            setup.append(comma).append(quote(k.kernel().name())).append(":").append(quote("kernels/" + k.kernel().name() + ".wgsl"));
            comma = ",";
        }
        setup.append("},\"resources\":{");
        comma = "";
        for (var file : files(classes)) {
            String name = classes.relativize(file).toString().replace(java.io.File.separatorChar, '/');
            if (name.endsWith(".class")) {
                continue;
            }
            String place = name.startsWith(FOLDER + "/") ? name.substring(FOLDER.length() + 1) : "togo/data/" + name;
            if (!name.startsWith(FOLDER + "/")) {
                Files.createDirectories(to.resolve(place).getParent());
                Files.copy(file, to.resolve(place));
            }
            setup.append(comma).append(quote(name)).append(":").append(quote(place));
            comma = ",";
        }
        Files.writeString(own.resolve("setup.json"), setup.append("}}"));
        Files.copy(js, own.resolve("demo.js"));
        for (String name : List.of("gpu.js", "png.js", "worker.js")) {
            Files.writeString(own.resolve(name), part(name));
        }
        var start = new StringBuilder("window.togoAnswers = [");
        comma = "";
        for (var a : answers) {
            start.append(comma).append("{ method: ").append(quote(a.method())).append(", path: ").append(quote(a.path())).append(" }");
            comma = ", ";
        }
        start.append("]\nwindow.togoMissing = [").append(String.join(", ", missing.stream().map(Page::quote).toList())).append("]\n");
        Files.writeString(own.resolve("page.js"), start + part("page.js"));
    }

    private static String part(String name) throws IOException {
        try (InputStream in = Page.class.getResourceAsStream("/togo/site/" + name)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static final Pattern LINK = Pattern.compile("(\\b(?:src|href|poster)\\s*=\\s*[\"']|url\\(\\s*[\"']?|\\bfrom\\s*[\"']|\\bimport\\s*\\(?\\s*[\"'])/(?!/)([^\"')]*)");
    private static final Pattern FIRST = Pattern.compile("<script\\b|<link\\b|<style\\b|</head>|<body\\b", Pattern.CASE_INSENSITIVE);

    /** A site can be in a folder of a server, so links must not begin at the server's top. In an HTML file, our script comes before all others. */
    static String links(String text, Path file) {
        String up = "../".repeat(file.getNameCount() - 1);
        boolean html = file.toString().endsWith("html") || file.toString().endsWith(".htm");
        text = LINK.matcher(text).replaceAll(m -> {
            boolean script = m.group(1).startsWith("from") || m.group(1).startsWith("import");
            String place = up + m.group(2);
            return Matcher.quoteReplacement(m.group(1) + (script && up.isEmpty() || place.isEmpty() ? "./" : "") + place);
        });
        if (html) {
            var first = FIRST.matcher(text);
            int at = first.find() ? first.start() : text.length();
            text = text.substring(0, at) + "<script src=\"" + up + "togo/page.js\"></script>\n" + text.substring(at);
        }
        return text;
    }

    static String quote(String text) {
        var out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '<' -> out.append("\\u003c");
                default -> out.append(c < ' ' ? String.format("\\u%04x", (int) c) : c);
            }
        }
        return out.append('"').toString();
    }
}
