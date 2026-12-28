package togo.web;

import io.quarkus.websockets.next.CloseReason;
import io.quarkus.websockets.next.WebSocketConnection;
import io.vertx.core.buffer.Buffer;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import java.io.ByteArrayOutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jboss.logging.Logger;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/** Takes the place of the web server: the page's sockets and questions arrive here, and go to the endpoints of the demo. */
public final class Server {

    private static final Logger LOG = Logger.getLogger("Demo");

    /** A class with WebSocket. The tool writes one of these for each. */
    public abstract static class Socket {

        private final Pattern path;
        private final String[] names;

        protected Socket(String path, String... names) {
            this.path = Pattern.compile(path);
            this.names = names;
        }

        public void open(WebSocketConnection from) throws Throwable {
        }

        public void text(WebSocketConnection from, String text) throws Throwable {
            LOG.warnf("%s does not listen to text", from.handshakeRequest().path());
        }

        public void bytes(WebSocketConnection from, byte[] bytes) throws Throwable {
            LOG.warnf("%s does not listen to bytes", from.handshakeRequest().path());
        }

        public void close(WebSocketConnection from, CloseReason reason) throws Throwable {
        }
    }

    /** A method with GET or POST. The tool writes one of these for each. */
    public abstract static class Answer {

        private final String method, type;
        private final Pattern path;
        private final String[] names;

        protected Answer(String method, String type, String path, String... names) {
            this.method = method;
            this.type = type;
            this.path = Pattern.compile(path);
            this.names = names;
        }

        public abstract Object to(Question question) throws Throwable;
    }

    /** What the page asks. */
    public static final class Question {

        private final Map<String, String> path, query, headers;
        public final byte[] body;

        Question(Map<String, String> path, Map<String, String> query, Map<String, String> headers, byte[] body) {
            this.path = path;
            this.query = query;
            this.headers = headers;
            this.body = body;
        }

        public String path(String name) {
            return path.get(name);
        }

        public String query(String name) {
            return query.get(name);
        }

        public String header(String name) {
            String mine = Server.header(name);
            return mine != null ? mine : headers.get(name.toLowerCase());
        }

        public String text() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    private static final class Line {

        final Socket socket;
        final WebSocketConnection connection;
        final ArrayDeque<Work> events = new ArrayDeque<>();
        boolean busy;

        Line(Socket socket, WebSocketConnection connection) {
            this.socket = socket;
            this.connection = connection;
        }

        /** One after the other, in the order in which they came. */
        void add(Work work) {
            events.add(work);
            if (!busy) {
                busy = true;
                new Thread(this::work, "socket " + connection.handshakeRequest().path()).start();
            }
        }

        private void work() {
            for (Work next; (next = events.poll()) != null;) {
                try {
                    next.run();
                } catch (Throwable e) {
                    LOG.error("The socket " + connection.handshakeRequest().path() + " failed", e);
                    Js.trouble("Something did not work: " + e);
                    connection.closeAndAwait(CloseReason.INTERNAL_SERVER_ERROR);
                }
            }
            busy = false;
        }
    }

    private interface Work {
        void run() throws Throwable;
    }

    @JSFunctor
    private interface Hears extends JSObject {
        void message(JSObject message);
    }

    private static final Map<Integer, Line> LINES = new LinkedHashMap<>();
    private static List<Socket> sockets = List.of();
    private static List<Answer> answers = List.of();
    private static Work begin;
    private static boolean started;

    private Server() {
    }

    /** What happens at the start of the demo. */
    public interface Start {
        void run() throws Throwable;
    }

    public static void prepare(List<Socket> all, List<Answer> some, Start start) {
        sockets = all;
        answers = some;
        begin = start::run;
    }

    /** From here on the page is heard. */
    public static void start() {
        if (started) {
            return;
        }
        started = true;
        try {
            begin.run();
        } catch (Throwable e) {
            LOG.error("The demo did not start", e);
            Js.trouble("The demo did not start: " + e.getMessage());
            return;
        }
        listen(Server::hear);
    }

    /** Demos end themselves when their page is closed. Here that needs no help, and whoever is still looking keeps the demo. */
    public static void end() {
        LOG.info("The demo wanted to end. It ends with its page");
    }

    @JSBody(params = "hears", script = "togo.listen(hears);")
    private static native void listen(Hears hears);

    public static Collection<WebSocketConnection> connections() {
        var all = new ArrayList<WebSocketConnection>();
        LINES.values().forEach(l -> all.add(l.connection));
        return all;
    }

    /** Demos ask who calls, to answer only their own page. Nobody else can call here, so this says what they expect. */
    public static String header(String name) {
        return switch (name.toLowerCase()) {
            case "origin" -> "http://localhost:" + Config.text("quarkus.http.port", "8080");
            case "host" -> "localhost:" + Config.text("quarkus.http.port", "8080");
            default -> null;
        };
    }

    /** This comes from JavaScript, so it must not wait for anything. */
    private static void hear(JSObject message) {
        int id = (int) Js.number(message, "id");
        switch (Js.text(message, "kind")) {
            case "open" -> open(id, Js.text(message, "path"), Js.text(message, "query"));
            case "ask" -> new Thread(() -> answer(id, message), "answer").start();
            case "text" -> {
                var line = LINES.get(id);
                if (line != null) {
                    String text = Js.text(message, "text");
                    line.add(() -> line.socket.text(line.connection, text));
                }
            }
            case "bytes" -> {
                var line = LINES.get(id);
                if (line != null) {
                    byte[] bytes = Js.bytes(Js.get(message, "bytes"));
                    line.add(() -> line.socket.bytes(line.connection, bytes));
                }
            }
            case "close" -> {
                var line = LINES.get(id);
                if (line != null) {
                    line.add(() -> line.connection.closeAndAwait(new CloseReason((int) Js.number(message, "code"), Js.text(message, "reason"))));
                }
            }
            default -> throw new IllegalArgumentException(Js.text(message, "kind"));
        }
    }

    private static void open(int id, String path, String query) {
        var m = Js.object();
        Js.put(m, "id", id);
        for (var socket : sockets) {
            var found = match(socket.path, socket.names, path);
            if (found != null) {
                var line = new Line(socket, new WebSocketConnection(id, path, query, found));
                LINES.put(id, line);
                line.add(() -> {
                    Js.put(m, "kind", "opened");
                    Js.tell(m);
                    socket.open(line.connection);
                });
                return;
            }
        }
        LOG.warn("Nobody listens at " + path);
        Js.put(m, "kind", "closed");
        Js.put(m, "code", 1006);
        Js.put(m, "reason", "");
        Js.put(m, "failed", true);
        Js.tell(m);
    }

    /** Only for WebSocketConnection. */
    public static void gone(WebSocketConnection connection, CloseReason reason) {
        var line = LINES.remove(Integer.parseInt(connection.id()));
        if (line != null) {
            line.events.clear();
            line.add(() -> line.socket.close(connection, reason));
        }
    }

    private static Map<String, String> match(Pattern pattern, String[] names, String path) {
        var m = pattern.matcher(path);
        if (!m.matches()) {
            return null;
        }
        var all = new HashMap<String, String>();
        for (int i = 0; i < names.length; i++) {
            all.put(names[i], decode(m.group(i + 1).replace("+", "%2B")));
        }
        return all;
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private static void answer(int id, JSObject message) {
        String path = Js.text(message, "path"), method = Js.text(message, "method");
        Response response = Response.status(404).build();
        String type = null;
        for (var answer : answers) {
            var found = answer.method.equals(method) ? match(answer.path, answer.names, path) : null;
            if (found != null) {
                type = answer.type;
                response = ask(answer, new Question(found, query(Js.text(message, "query")), headers(Js.get(message, "headers")), Js.get(message, "body") == null ? new byte[0] : Js.bytes(Js.get(message, "body"))));
                break;
            }
        }
        var m = Js.object();
        Js.put(m, "kind", "answer");
        Js.put(m, "id", id);
        var headers = Js.list();
        byte[] body = null;
        try {
            var thing = response.getEntity();
            body = bytes(thing);
            if (type == null || type.equals("*/*")) {
                type = thing instanceof String ? "text/plain;charset=UTF-8" : thing instanceof byte[] || thing instanceof StreamingOutput ? "application/octet-stream" : "application/json;charset=UTF-8";
            }
        } catch (Throwable e) {
            LOG.error(method + " " + path + " failed", e);
            response = Response.status(500).build();
        }
        if (body != null && !response.headers().containsKey("Content-Type")) {
            header(headers, "Content-Type", type);
        }
        response.headers().forEach((name, value) -> header(headers, name, value));
        Js.put(m, "headers", headers);
        Js.put(m, "status", response.getStatus());
        Js.tell(m, "body", Js.memory(body == null ? new byte[0] : body));
    }

    private static void header(JSObject to, String name, String value) {
        var pair = Js.list();
        Js.add(pair, name);
        Js.add(pair, value);
        Js.add(to, pair);
    }

    private static Response ask(Answer answer, Question question) {
        try {
            var result = answer.to(question);
            return result instanceof Response r ? r : result == null ? Response.status(204).build() : Response.ok(result).build();
        } catch (WebApplicationException e) {
            return e.getResponse();
        } catch (Throwable e) {
            LOG.error("No answer", e);
            Js.trouble("Something did not work: " + e);
            return Response.status(500).build();
        }
    }

    private static byte[] bytes(Object thing) throws Exception {
        return switch (thing) {
            case null -> null;
            case byte[] b -> b;
            case String s -> s.getBytes(StandardCharsets.UTF_8);
            case Buffer b -> b.getBytes();
            case java.io.InputStream in -> in.readAllBytes();
            case StreamingOutput out -> {
                var to = new ByteArrayOutputStream();
                out.write(to);
                yield to.toByteArray();
            }
            default -> Json.write(thing).getBytes(StandardCharsets.UTF_8);
        };
    }

    /** Only for what the tool writes. */
    public static String or(String value, String otherwise) {
        return value == null ? otherwise : value;
    }

    public static <T> T perhaps(String value, java.util.function.Function<String, T> change) {
        return value == null ? null : change.apply(value);
    }

    private static Map<String, String> query(String text) {
        var all = new HashMap<String, String>();
        if (text != null && !text.isEmpty()) {
            for (String part : text.split("&")) {
                int at = part.indexOf('=');
                all.putIfAbsent(decode(at < 0 ? part : part.substring(0, at)), at < 0 ? "" : decode(part.substring(at + 1)));
            }
        }
        return all;
    }

    private static Map<String, String> headers(JSObject list) {
        var all = new HashMap<String, String>();
        for (int i = 0; i + 1 < Js.length(list); i += 2) {
            all.put(Js.textAt(list, i).toLowerCase(), Js.textAt(list, i + 1));
        }
        return all;
    }
}
