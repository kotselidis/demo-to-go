package togo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Small demos go the whole way: through the tool, and into a real browser. */
class WholeWayTest {

    private static final Path DEMOS = Path.of("src/test/demos");

    @TempDir
    Path folder;

    private record Run(int status, String said) {
    }

    private static Run run(String... args) throws Exception {
        var before = System.out;
        var said = new ByteArrayOutputStream();
        System.setOut(new PrintStream(said, true, StandardCharsets.UTF_8));
        try {
            return new Run(Main.run(List.of(args)), said.toString(StandardCharsets.UTF_8));
        } finally {
            System.setOut(before);
        }
    }

    private static List<String> open(Path project) throws Exception {
        var server = Main.serve(project, 0);
        try {
            return Chrome.listen("http://localhost:" + server.getAddress().getPort() + "/", 60);
        } finally {
            server.stop(0);
        }
    }

    /** Hundreds of small things that Java does: the browser has to say the same as the JVM, letter by letter. */
    @Test
    void javaIsTheSameInTheBrowser() throws Exception {
        assumeTrue(Chrome.program() != null, "There is no Chrome");
        var to = folder.resolve("parity");
        var recipe = Files.createDirectory(folder.resolve("recipe"));
        Files.writeString(recipe.resolve("togo.txt"), "main: demo.parity.Main\n");
        var run = run("convert", DEMOS.resolve("parity").toString(), "--recipe", recipe.toString(), "-o", to.toString());
        assertEquals(0, run.status, run.said);

        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Duser.language=en", "-Duser.country=US", "-cp", to.resolve("target/classes").toString(), "demo.parity.Main")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        var jvm = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> l.startsWith("SAYS ") && !l.equals("SAYS done")).map(l -> l.substring(5)).toList();
        var browser = open(to);
        assertTrue(jvm.size() > 200);
        for (int i = 0; i < jvm.size(); i++) {
            assertEquals(jvm.get(i), i < browser.size() ? browser.get(i) : null);
        }
        assertEquals(jvm.size(), browser.size());
    }

    /** Kernels, HTTP, a WebSocket and JSON. */
    @Test
    void aWholeDemoRunsInTheBrowser() throws Exception {
        assumeTrue(Chrome.program() != null, "There is no Chrome");
        assumeTrue(webGpu(), "TORNADOVM_HOME is no TornadoVM with the WebGPU backend");
        var to = folder.resolve("small");
        var run = run("convert", DEMOS.resolve("small").toString(), "-o", to.toString(), "--note", "It is small.");
        assertEquals(0, run.status, run.said);
        assertTrue(run.said.contains("2 of 2"), run.said);
        assertEquals(List.of(
                "{\"sum\":" + sum(3) + ",\"more\":{\"name\":\"A B\"}}",
                "{\"name\":\"TABLE\",\"places\":[[1,2],[],[3]],\"parts\":[{\"name\":\"table\",\"places\":[[1,2],[],[3]],\"parts\":null}]}",
                "404",
                "hello",
                "10 gives " + sum(10)), open(to));
    }

    private static long sum(int from) {
        return LongStream.range(from, from + 1000).map(n -> 2 * n * n + 7).sum();
    }

    private static boolean webGpu() throws Exception {
        String home = System.getenv("TORNADOVM_HOME");
        if (home == null || !Files.isExecutable(Path.of(home, "bin/tc"))) {
            return false;
        }
        var tc = new ProcessBuilder(home + "/bin/tc", "emit", "--target", "webgpu", "--cp", ".", "No", "no").redirectErrorStream(true).start();
        return !new String(tc.getInputStream().readAllBytes()).contains("--target takes");
    }

    @Test
    void saysWhatCannotGo() throws Exception {
        var run = run("check", DEMOS.resolve("stubborn").toString());
        assertEquals(1, run.status);
        assertTrue(run.said.contains("3 things stand in the way"), run.said);
        assertTrue(run.said.contains("demo.stubborn.Main.program (Main.java:27): It needs java.lang.ProcessBuilder") || run.said.contains("demo.stubborn.Main.program (Main.java:26): It needs java.lang.ProcessBuilder"), run.said);
        assertTrue(run.said.contains("Its euros, a java.math.BigDecimal, cannot be read from JSON"), run.said);
        assertTrue(run.said.contains("index.html: The page asks for /api/program with an element"), run.said);
    }

    /** Where something stands in the way, there is a project to work on, but no page that does less than the demo. */
    @Test
    void makesNoPageThatSilentlyDoesLess() throws Exception {
        var to = folder.resolve("stubborn");
        var run = run("convert", DEMOS.resolve("stubborn").toString(), "-o", to.toString());
        assertEquals(1, run.status);
        assertTrue(Files.exists(to.resolve("pom.xml")));
        assertFalse(Files.exists(to.resolve("target/site")));
    }

    /** Browsers ask for a part of a file when the visitor jumps to another place in a sound or a film. */
    @Test
    void sendsPartsOfAFile() throws Exception {
        var site = Files.createDirectories(folder.resolve("target/site"));
        Files.writeString(site.resolve("index.html"), "<p>Listen</p>");
        Files.writeString(site.resolve("sound.mp3"), "0123456789");
        var server = Main.serve(folder, 0);
        try (var http = java.net.http.HttpClient.newHttpClient()) {
            var place = java.net.URI.create("http://localhost:" + server.getAddress().getPort() + "/sound.mp3");
            var asked = new java.util.LinkedHashMap<String, String>();
            for (String range : List.of("bytes=2-4", "bytes=7-", "bytes=8-99", "bytes=10-", "")) {
                var ask = java.net.http.HttpRequest.newBuilder(place);
                if (!range.isEmpty()) {
                    ask.header("Range", range);
                }
                var answer = http.send(ask.build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                asked.put(range, answer.statusCode() + " " + answer.body() + " " + answer.headers().firstValue("Content-Range").orElse(""));
            }
            assertEquals(List.of("206 234 bytes 2-4/10", "206 789 bytes 7-9/10", "206 89 bytes 8-9/10", "416  bytes */10", "200 0123456789 "), List.copyOf(asked.values()));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void writesOnlyIntoANewFolder() throws Exception {
        Files.writeString(folder.resolve("mine.txt"), "mine");
        assertThrows(Problem.Stop.class, () -> run("convert", DEMOS.resolve("stubborn").toString(), "-o", folder.toString()));
        assertThrows(Problem.Stop.class, () -> run("convert", DEMOS.resolve("stubborn").toString(), "-o", DEMOS.resolve("stubborn/web").toString()));
        assertEquals("mine", Files.readString(folder.resolve("mine.txt")));
    }
}
