package togo;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What people type. */
public final class Main {

    private static final String HELP = """
            Turns a TornadoVM demo with a web page into a site that runs in the browser alone.

              togo check <demo>...                     says what can go into the browser, and what stands in the way
              togo convert <demo> -o <folder>          writes a project that builds the site, and builds it
              togo build <folder>                      builds the site of such a project again
              togo serve <folder> [port]               shows the site on this computer

            For convert, and for check with one demo:
              --recipe <folder>                        changes for this demo: a togo.txt, a changes.patch, or files that take the place of its own
              --leave-out <class or method>=<words>    does without it, and tells the visitor so
              --note <words>                           something else that the visitor should know
              --file <place>=<address or file>         a large file that the page needs, such as data/stars.bin
            """;

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        try {
            int status = run(List.of(args));
            if (status != 0) {
                fail("");
            }
        } catch (Problem.Stop e) {
            fail(e.getMessage());
        }
    }

    /** In Maven the JVM is Maven's own, so it has to hear of a failure in its own way. */
    private static void fail(String why) {
        if (Thread.currentThread().getThreadGroup().getName().startsWith("togo.Main")) {
            throw new IllegalStateException(why.isEmpty() ? "The site was not built. The reasons are above" : why);
        }
        if (!why.isEmpty()) {
            System.err.println(why);
        }
        System.exit(1);
    }

    static int run(List<String> args) throws IOException {
        var plain = new ArrayList<String>();
        var options = new LinkedHashMap<String, List<String>>();
        for (int i = 1; i < args.size(); i++) {
            String a = args.get(i);
            if (a.startsWith("-")) {
                if (!List.of("-o", "--recipe", "--leave-out", "--note", "--file").contains(a) || i + 1 == args.size()) {
                    throw new Problem.Stop("What is " + a + "?\n\n" + HELP);
                }
                options.computeIfAbsent(a, k -> new ArrayList<>()).add(args.get(++i));
            } else {
                plain.add(a);
            }
        }
        String what = args.isEmpty() ? "help" : args.getFirst();
        switch (what) {
            case "check" -> {
                need(!plain.isEmpty() && !options.containsKey("-o") && (plain.size() == 1 || options.isEmpty()));
                int worst = 0;
                for (String demo : plain) {
                    try {
                        worst = Math.max(worst, check(Path.of(demo), options));
                    } catch (Problem.Stop e) {
                        if (plain.size() == 1) {
                            throw e;
                        }
                        System.out.println("\n" + Path.of(demo).toAbsolutePath().normalize().getFileName() + ": cannot go into the browser\n  " + e.getMessage().replace("\n", "\n  "));
                        worst = 1;
                    }
                }
                return worst;
            }
            case "convert" -> {
                need(plain.size() == 1 && options.getOrDefault("-o", List.of()).size() == 1);
                return convert(Path.of(plain.getFirst()), Path.of(options.get("-o").getFirst()), options);
            }
            case "build" -> {
                need(plain.size() == 1 && options.isEmpty());
                return build(Path.of(plain.getFirst()));
            }
            case "serve" -> {
                need(!plain.isEmpty() && plain.size() < 3 && options.isEmpty());
                serve(Path.of(plain.getFirst()), plain.size() > 1 ? Integer.parseInt(plain.get(1)) : 8400);
                return 0;
            }
            default -> {
                System.out.print(HELP);
                return what.equals("help") || what.equals("--help") || what.equals("-h") ? 0 : 1;
            }
        }
    }

    private static void need(boolean fine) {
        if (!fine) {
            throw new Problem.Stop(HELP);
        }
    }

    private static Settings settings(Map<String, List<String>> options) {
        var s = Settings.none();
        for (String o : options.getOrDefault("--leave-out", List.of())) {
            int at = o.indexOf('=');
            if (at < 1 || o.substring(at + 1).isBlank()) {
                throw new Problem.Stop("--leave-out needs words for the visitor, such as --leave-out \"demo.baby.Voice=The narrator is silent here.\"");
            }
            s.leftOut().put(o.substring(0, at).strip(), o.substring(at + 1).strip());
        }
        s.notes().addAll(options.getOrDefault("--note", List.of()));
        for (String f : options.getOrDefault("--file", List.of())) {
            int at = f.indexOf('=');
            if (at < 1 || f.substring(at + 1).isBlank()) {
                throw new Problem.Stop("--file needs a place and where the file comes from, such as --file data/stars.bin=https://example.org/stars.bin");
            }
            s.files().put(f.substring(0, at), f.substring(at + 1));
        }
        return s;
    }

    /** Large files are kept beside the project's src, so that they are fetched only once. @return how large they are */
    private static long files(Path project, Path site, Map<String, String> files) throws IOException {
        long size = 0;
        for (var f : files.entrySet()) {
            var kept = project.resolve("files").resolve(f.getKey()).normalize();
            var place = site.resolve(f.getKey()).normalize();
            if (!kept.startsWith(project.resolve("files").normalize()) || !place.startsWith(site.normalize())) {
                throw new Problem.Stop(f.getKey() + " is outside of the site");
            }
            if (!Files.exists(kept)) {
                Files.createDirectories(kept.getParent());
                var part = Files.createTempFile(kept.getParent(), "togo", ".part");
                try (var in = f.getValue().matches("https?://.*") ? java.net.URI.create(f.getValue()).toURL().openStream() : Files.newInputStream(Path.of(f.getValue()))) {
                    System.out.println("Fetching " + f.getKey() + " from " + f.getValue());
                    Files.copy(in, part, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    Files.move(part, kept);
                } catch (IOException e) {
                    throw new Problem.Stop(f.getKey() + " did not come from " + f.getValue() + ": " + e.getMessage());
                } finally {
                    Files.deleteIfExists(part);
                }
            }
            Files.createDirectories(place.getParent());
            Files.copy(kept, place, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            size += Files.size(kept);
        }
        return size;
    }

    private static Path recipe(Map<String, List<String>> options) {
        var all = options.get("--recipe");
        if (all == null) {
            return null;
        }
        var folder = Path.of(all.getLast());
        if (!Files.isDirectory(folder)) {
            throw new Problem.Stop("There is no recipe in " + folder);
        }
        return folder;
    }

    private static int check(Path demo, Map<String, List<String>> options) throws IOException {
        var work = Files.createTempDirectory("togo");
        try {
            Project.create(demo, work.resolve("demo"), recipe(options), settings(options));
            var project = work.resolve("demo");
            var result = new Build(Project.compile(project), Settings.read(project.resolve(Settings.FILE)), work.resolve("kernels"), work.resolve("work"), work.resolve("site")).run();
            System.out.println("\n" + Report.of(demo.toAbsolutePath().normalize().getFileName().toString(), result));
            return result.works() ? 0 : 1;
        } finally {
            Project.delete(work);
        }
    }

    private static int convert(Path demo, Path to, Map<String, List<String>> options) throws IOException {
        if (Files.exists(to)) {
            try (var inside = Files.list(to)) {
                if (inside.findAny().isPresent()) {
                    throw new Problem.Stop(to + " is not empty. The tool writes only into a new folder");
                }
            }
        }
        if (to.toAbsolutePath().normalize().startsWith(demo.toAbsolutePath().normalize())) {
            throw new Problem.Stop(to + " is inside of the demo, and the tool does not touch the demo");
        }
        Project.create(demo, to, recipe(options), settings(options));
        int status = build(to);
        if (status != 0) {
            System.out.println("The project is in " + to + ". Change its Java, or let " + Settings.FILE + " leave something out, and then: togo build " + to);
        }
        return status;
    }

    /** Also what Maven calls in a converted project. */
    private static int build(Path project) throws IOException {
        if (!Files.exists(project.resolve(Settings.FILE))) {
            throw new Problem.Stop(project + " was not made by togo convert");
        }
        boolean maven = Thread.currentThread().getThreadGroup().getName().startsWith("togo.Main");
        var classes = maven ? project.resolve("target/classes") : Project.compile(project);
        var site = project.resolve("target/site");
        Project.delete(site); // if this fails, an old site would look as if it was the new one
        var settings = Settings.read(project.resolve(Settings.FILE));
        var result = new Build(classes, settings, project.resolve("src/main/wgsl"), project.resolve("target/togo"), site).run();
        System.out.println(Report.of(project.toAbsolutePath().normalize().getFileName().toString(), result));
        if (!result.works()) {
            return 1;
        }
        long more = files(project, site, settings.files());
        System.out.printf("The site is in %s, %.1f MB%n", site, (result.size() + more) / 1e6);
        return 0;
    }

    private static final Map<String, String> TYPES = Map.ofEntries(Map.entry("html", "text/html; charset=utf-8"), Map.entry("js", "text/javascript; charset=utf-8"), Map.entry("mjs", "text/javascript; charset=utf-8"), Map.entry("css", "text/css; charset=utf-8"), Map.entry("json", "application/json"), Map.entry("svg", "image/svg+xml"), Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"), Map.entry("webp", "image/webp"), Map.entry("mp3", "audio/mpeg"), Map.entry("mp4", "video/mp4"), Map.entry("wgsl", "text/plain; charset=utf-8"), Map.entry("wasm", "application/wasm"));

    static HttpServer serve(Path project, int port) throws IOException {
        var site = (Files.isDirectory(project.resolve("target/site")) ? project.resolve("target/site") : project).toRealPath();
        if (!Files.exists(site.resolve("index.html"))) {
            throw new Problem.Stop("There is no site in " + project + ". togo build makes it");
        }
        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        } catch (java.net.BindException e) {
            throw new Problem.Stop("Another program uses port " + port + ". Name another one: togo serve " + project + " " + (port + 1));
        }
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/", ask -> {
            try (ask) {
                String path = ask.getRequestURI().getPath();
                var file = site.resolve(path.substring(1) + (path.endsWith("/") ? "index.html" : "")).normalize();
                if (!file.startsWith(site) || !Files.isRegularFile(file)) {
                    ask.sendResponseHeaders(404, -1);
                    return;
                }
                String name = file.getFileName().toString();
                ask.getResponseHeaders().set("Content-Type", TYPES.getOrDefault(name.substring(name.lastIndexOf('.') + 1), "application/octet-stream"));
                ask.getResponseHeaders().set("Cache-Control", "no-cache");
                boolean head = ask.getRequestMethod().equals("HEAD");
                ask.getResponseHeaders().set("Accept-Ranges", "bytes");
                long size = Files.size(file), from = 0, to = size - 1;
                var part = java.util.regex.Pattern.compile("bytes=(\\d{1,18})-(\\d{0,18})").matcher(String.valueOf(ask.getRequestHeaders().getFirst("Range")));
                boolean some = part.matches(); // sound and films ask for the part that is played
                if (some) {
                    from = Long.parseLong(part.group(1));
                    to = part.group(2).isEmpty() ? to : Math.min(to, Long.parseLong(part.group(2)));
                    if (from > to) {
                        ask.getResponseHeaders().set("Content-Range", "bytes */" + size);
                        ask.sendResponseHeaders(416, -1);
                        return;
                    }
                    ask.getResponseHeaders().set("Content-Range", "bytes " + from + "-" + to + "/" + size);
                }
                long length = to - from + 1;
                ask.sendResponseHeaders(some ? 206 : 200, head || length == 0 ? -1 : length);
                if (!head && length > 0) {
                    try (var in = Files.newInputStream(file)) {
                        in.skipNBytes(from);
                        var piece = new byte[1 << 16];
                        for (int n; length > 0 && (n = in.read(piece, 0, (int) Math.min(piece.length, length))) > 0; length -= n) {
                            ask.getResponseBody().write(piece, 0, n);
                        }
                    }
                }
            }
        });
        server.start();
        System.out.println("http://localhost:" + server.getAddress().getPort());
        return server;
    }
}
