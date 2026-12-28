package togo;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.regex.Pattern;

/** A real browser without a window. It opens a page and hears what the page writes to its console. */
final class Chrome {

    private static final List<String> PLACES = List.of("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", "/usr/bin/google-chrome", "/usr/bin/google-chrome-stable", "/usr/bin/chromium", "/usr/bin/chromium-browser", "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe");

    private Chrome() {
    }

    /** @return the program, or null where there is none. The variable CHROME can name it */
    static Path program() {
        String named = System.getenv("CHROME");
        return named != null ? Path.of(named) : PLACES.stream().map(Path::of).filter(Files::isExecutable).findFirst().orElse(null);
    }

    /** @return all lines that the page says after "SAYS ", until it says "done" */
    static List<String> listen(String address, int seconds) throws IOException, InterruptedException {
        var home = Files.createTempDirectory("togo-chrome");
        var process = new ProcessBuilder(program().toString(), "--headless=new", "--remote-debugging-port=0", "--user-data-dir=" + home, "--no-first-run", "--enable-unsafe-webgpu", "about:blank")
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try (var client = HttpClient.newHttpClient()) {
            var port = home.resolve("DevToolsActivePort");
            for (int i = 0; i < 200 && !(Files.exists(port) && Files.size(port) > 0); i++) {
                Thread.sleep(100);
            }
            String at = "http://127.0.0.1:" + Files.readAllLines(port).getFirst() + "/json/list";
            var page = Pattern.compile("ws://[^\"]*/page/[^\"]*");
            String socket = null;
            for (int i = 0; i < 100 && socket == null; i++) {
                var found = page.matcher(client.send(HttpRequest.newBuilder(URI.create(at)).build(), HttpResponse.BodyHandlers.ofString()).body());
                socket = found.find() ? found.group() : null;
                Thread.sleep(50);
            }
            var heard = new Listener();
            var talk = client.newWebSocketBuilder().buildAsync(URI.create(socket), heard).join();
            talk.sendText("{\"id\":1,\"method\":\"Runtime.enable\"}", true).join();
            talk.sendText("{\"id\":3,\"method\":\"Target.setAutoAttach\",\"params\":{\"autoAttach\":true,\"waitForDebuggerOnStart\":true,\"flatten\":true}}", true).join();
            talk.sendText("{\"id\":2,\"method\":\"Page.navigate\",\"params\":{\"url\":\"" + address + "\"}}", true).join();
            long end = System.nanoTime() + seconds * 1_000_000_000L;
            while (!heard.done() && System.nanoTime() < end) {
                Thread.sleep(50);
            }
            talk.abort();
            if (!heard.done()) {
                throw new AssertionError("The page did not come to its end. It said " + heard.all());
            }
            return heard.all().stream().filter(l -> l.startsWith("SAYS ") && !l.equals("SAYS done")).map(l -> l.substring(5)).toList();
        } finally {
            process.destroy();
            process.waitFor();
            for (int i = 0; i < 20; i++) { // its helpers still write for a moment
                try {
                    Project.delete(home);
                    break;
                } catch (IOException e) {
                    Thread.sleep(100);
                }
            }
        }
    }

    private static final class Listener implements WebSocket.Listener {

        private final StringBuilder part = new StringBuilder();
        private final List<String> lines = new ArrayList<>();

        synchronized List<String> all() {
            return List.copyOf(lines);
        }

        synchronized boolean done() {
            return lines.contains("SAYS done");
        }

        @Override
        public synchronized CompletionStage<?> onText(WebSocket socket, CharSequence text, boolean last) {
            part.append(text);
            if (last) {
                var message = togo.web.Json.parse(part.toString());
                part.setLength(0);
                String what = message.has("method") ? message.get("method").asString() : "";
                if (what.equals("Target.attachedToTarget")) { // the worker with the demo's Java waits until we listen
                    String worker = message.get("params").get("sessionId").asString();
                    socket.sendText("{\"id\":4,\"sessionId\":\"" + worker + "\",\"method\":\"Runtime.enable\"}", true)
                            .thenCompose(s -> s.sendText("{\"id\":5,\"sessionId\":\"" + worker + "\",\"method\":\"Runtime.runIfWaitingForDebugger\"}", true));
                } else if (what.equals("Runtime.consoleAPICalled")) {
                    message.get("params").get("args").forEach(a -> {
                        if (a.has("value")) {
                            lines.add(a.get("value").asString());
                        }
                    });
                }
            }
            socket.request(1);
            return null;
        }
    }
}
