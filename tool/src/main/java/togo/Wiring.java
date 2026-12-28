package togo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Writes the Java that does what Quarkus does in the server: it makes the objects, gives them to each other, and brings the page's messages to them. */
final class Wiring {

    private static final String INJECT = "jakarta/inject/Inject", CONFIG = "org/eclipse/microprofile/config/inject/ConfigProperty", OBSERVES = "jakarta/enterprise/event/Observes", SOCKET = "io/quarkus/websockets/next/WebSocket", NEXT = "io/quarkus/websockets/next/";
    private static final List<String> SCOPES = List.of("jakarta/inject/Singleton", "jakarta/enterprise/context/ApplicationScoped", "jakarta/enterprise/context/Dependent", "io/quarkus/runtime/Startup", SOCKET, "jakarta/ws/rs/Path");
    private static final List<String> VERBS = List.of("GET", "POST", "PUT", "DELETE", "PATCH");
    /** Annotations that this class knows, or that change nothing here. */
    private static final Set<String> KNOWN = Set.of(INJECT, CONFIG, OBSERVES, SOCKET, "jakarta/inject/Singleton", "jakarta/enterprise/context/ApplicationScoped", "jakarta/enterprise/context/Dependent", "io/quarkus/runtime/Startup", "io/quarkus/runtime/annotations/QuarkusMain", "io/quarkus/runtime/annotations/RegisterForReflection",
            "jakarta/annotation/PostConstruct", "jakarta/annotation/PreDestroy", "jakarta/annotation/Priority", "io/quarkus/arc/Unremovable", "io/smallrye/common/annotation/Blocking", "io/smallrye/common/annotation/NonBlocking", "io/smallrye/common/annotation/RunOnVirtualThread",
            NEXT + "OnOpen", NEXT + "OnClose", NEXT + "OnTextMessage", NEXT + "OnBinaryMessage", NEXT + "OnError", NEXT + "PathParam", "jakarta/ws/rs/Path", "jakarta/ws/rs/Produces", "jakarta/ws/rs/Consumes", "jakarta/ws/rs/GET", "jakarta/ws/rs/POST", "jakarta/ws/rs/PUT", "jakarta/ws/rs/DELETE", "jakarta/ws/rs/PATCH",
            "jakarta/ws/rs/PathParam", "jakarta/ws/rs/QueryParam", "jakarta/ws/rs/HeaderParam", "jakarta/ws/rs/DefaultValue", "org/jboss/resteasy/reactive/RestPath", "org/jboss/resteasy/reactive/RestQuery", "org/jboss/resteasy/reactive/RestHeader", "com/fasterxml/jackson/annotation/JsonProperty");

    /** @param path a regular expression */
    record Answer(String method, String path, String text) {
    }

    private final Code code;
    private final Support support;
    private final StringBuilder out = new StringBuilder();
    private final Map<String, String> beans = new LinkedHashMap<>(); // class: name of the method that gives it
    final List<Problem> problems = new ArrayList<>();
    final List<Answer> answers = new ArrayList<>();
    final List<String> sockets = new ArrayList<>();

    Wiring(Code code, Support support) {
        this.code = code;
        this.support = support;
    }

    private void problem(ClassNode node, MethodNode method, String text) {
        problems.add(new Problem(Problem.Kind.CHANGE, Code.where(node, method == null ? "<init>" : method.name), Code.place(node, method == null ? 0 : Code.line(method)), text));
    }

    private static boolean has(List<AnnotationNode> all, String name) {
        return Code.annotation(all, name) != null;
    }

    private void check(ClassNode node, MethodNode method, List<AnnotationNode> all) {
        if (all != null) {
            for (var a : all) {
                String name = a.desc.substring(1, a.desc.length() - 1);
                if (name.endsWith("/JsonIgnoreProperties") && Boolean.TRUE.equals(Code.value(a, "ignoreUnknown")) && Code.value(a, "value") == null) {
                    continue; // what is unknown is always ignored
                }
                if (!KNOWN.contains(name) && (name.startsWith("jakarta/") || name.startsWith("io/quarkus/") || name.startsWith("io/smallrye/") || name.startsWith("org/jboss/resteasy/") || name.startsWith("org/eclipse/microprofile/") || name.startsWith("com/fasterxml/jackson/"))) {
                    problem(node, method, "@" + name.substring(name.lastIndexOf('/') + 1).replace('$', '.') + " does nothing in the browser");
                }
            }
        }
    }

    private static List<AnnotationNode> parameter(MethodNode m, int n) {
        return m.visibleParameterAnnotations == null || n >= m.visibleParameterAnnotations.length || m.visibleParameterAnnotations[n] == null ? List.of() : m.visibleParameterAnnotations[n];
    }

    private static String quote(String text) {
        return text == null ? "null" : "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    private String java(Type type) {
        return switch (type.getSort()) {
            case Type.ARRAY -> java(type.getElementType()) + "[]".repeat(type.getDimensions());
            case Type.OBJECT -> code.has(type.getInternalName()) ? code.source(type.getInternalName()) : support.place(type.getInternalName()).replace('/', '.').replace('$', '.');
            default -> type.getClassName();
        };
    }

    /** @param main the class with the main method, or null */
    String write(String main) {
        for (var node : code.classes.values()) {
            check(node, null, node.visibleAnnotations);
            node.fields.forEach(f -> check(node, null, f.visibleAnnotations));
            for (var m : node.methods) {
                check(node, m, m.visibleAnnotations);
                for (int i = 0; i < Type.getArgumentCount(m.desc); i++) {
                    check(node, m, parameter(m, i));
                }
            }
            if (SCOPES.stream().anyMatch(s -> has(node.visibleAnnotations, s)) && (node.access & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT)) == 0) {
                beans.put(node.name, "bean" + beans.size());
            }
        }
        out.append("package togo.app;\n\n/** Written by demo-to-go. */\npublic final class Start {\n\n    private static final tools.jackson.databind.ObjectMapper JSON = new tools.jackson.databind.ObjectMapper();\n    private static final io.quarkus.websockets.next.OpenConnections OPEN = new io.quarkus.websockets.next.OpenConnections();\n");
        beans.forEach((name, method) -> bean(code.classes.get(name), method));
        out.append("\n    public static void main(String[] args) throws Throwable {\n        togo.web.Config.load();\n        shapes();\n        togo.web.Server.prepare(java.util.List.of(");
        endpoints();
        out.append("), Start::begin);\n");
        out.append(main == null ? "        io.quarkus.runtime.Quarkus.run(args);\n" : "        " + code.source(main) + ".main(args);\n");
        out.append("    }\n\n    private static void begin() throws Throwable {\n");
        begin();
        out.append("    }\n\n    private static void shapes() {\n");
        wanted();
        code.classes.values().stream().filter(n -> "java/lang/Record".equals(n.superName) && n.recordComponents != null).forEach(this::shape);
        out.append("    }\n}\n");
        return out.toString();
    }

    // The objects

    private void bean(ClassNode node, String method) {
        String type = code.source(node.name);
        boolean many = has(node.visibleAnnotations, "jakarta/enterprise/context/Dependent");
        if (!many) {
            out.append("\n    private static ").append(type).append(" the_").append(method).append(";\n");
        }
        out.append("\n    private static synchronized ").append(type).append(" ").append(method).append("() throws Throwable {\n");
        if (!many) {
            out.append("        if (the_").append(method).append(" != null) {\n            return the_").append(method).append(";\n        }\n");
        }
        var makers = node.methods.stream().filter(m -> m.name.equals("<init>")).toList();
        var maker = makers.stream().filter(m -> has(m.visibleAnnotations, INJECT)).findFirst().orElse(makers.size() == 1 ? makers.getFirst() : makers.stream().filter(m -> m.desc.equals("()V")).findFirst().orElse(makers.getFirst()));
        out.append("        var bean = new ").append(type).append("(").append(arguments(node, maker, -1, null)).append(");\n");
        if (!many) {
            out.append("        the_").append(method).append(" = bean;\n");
        }
        var family = new ArrayList<ClassNode>();
        for (var n = node; n != null; n = code.classes.get(n.superName)) {
            family.addFirst(n);
        }
        for (var n : family) {
            for (FieldNode f : n.fields) {
                if (has(f.visibleAnnotations, INJECT) || has(f.visibleAnnotations, CONFIG)) {
                    out.append("        ((").append(code.source(n.name)).append(") bean).").append(f.name).append(" = ").append(given(node, null, Type.getType(f.desc), f.signature, f.visibleAnnotations)).append(";\n");
                }
            }
            for (var m : n.methods) {
                if (has(m.visibleAnnotations, INJECT) && !m.name.equals("<init>")) {
                    call("        ", n, m, "((" + code.source(n.name) + ") bean)", arguments(node, m, -1, null));
                }
            }
        }
        for (var n : family) {
            for (var m : n.methods) {
                if (has(m.visibleAnnotations, "jakarta/annotation/PostConstruct")) {
                    call("        ", n, m, "((" + code.source(n.name) + ") bean)", "");
                }
            }
        }
        out.append("        return bean;\n    }\n");
    }

    private void call(String indent, ClassNode node, MethodNode m, String on, String arguments) {
        if ((m.access & Opcodes.ACC_PRIVATE) != 0) {
            problem(node, m, "The method is private, so that only Quarkus can call it. Make it visible in its package");
            return;
        }
        out.append(indent).append(on).append(".").append(m.name).append("(").append(arguments).append(");\n");
    }

    /** @param special the parameter that gets something else, or -1 */
    private String arguments(ClassNode node, MethodNode m, int special, String instead) {
        var all = new ArrayList<String>();
        var types = Type.getArgumentTypes(m.desc);
        for (int i = 0; i < types.length; i++) {
            all.add(i == special ? instead : given(node, m, types[i], null, parameter(m, i)));
        }
        return String.join(", ", all);
    }

    /** What belongs into a field or parameter. */
    private String given(ClassNode node, MethodNode m, Type type, String signature, List<AnnotationNode> annotations) {
        var config = Code.annotation(annotations, CONFIG);
        if (config != null) {
            String name = quote(Code.text(config, "name", "")), otherwise = quote(Code.text(config, "defaultValue", null));
            if (type.getClassName().equals("java.util.Optional")) {
                if (signature != null && !signature.contains("Ljava/lang/String;")) {
                    problem(node, m, "Only an Optional<String> works for @ConfigProperty");
                }
                return "togo.web.Config.perhaps(" + name + ")";
            }
            String made = from(type, "togo.web.Config.text(" + name + ", " + otherwise + ")");
            if (made == null) {
                problem(node, m, "@ConfigProperty works for texts, numbers and booleans, not for " + type.getClassName());
                return "null";
            }
            return made;
        }
        String name = type.getSort() == Type.OBJECT ? support.place(type.getInternalName()) : type.getDescriptor();
        switch (name) {
            case "tools/jackson/databind/ObjectMapper" -> {
                return "JSON";
            }
            case "io/quarkus/websockets/next/OpenConnections" -> {
                return "OPEN";
            }
            case "org/jboss/logging/Logger" -> {
                return "org.jboss.logging.Logger.getLogger(" + quote(Code.dots(node.name)) + ")";
            }
            default -> { }
        }
        var fit = beans.keySet().stream().filter(b -> is(b, type.getSort() == Type.OBJECT ? type.getInternalName() : "")).toList();
        if (fit.size() == 1) {
            return beans.get(fit.getFirst()) + "()";
        }
        problem(node, m, fit.isEmpty() ? "Nobody in the browser can give it a " + type.getClassName() : "More than one class could be its " + type.getClassName());
        return type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY ? "null" : "0";
    }

    private boolean is(String name, String wanted) {
        if (name.equals(wanted)) {
            return true;
        }
        var node = code.classes.get(name);
        return node != null && (is(node.superName, wanted) || node.interfaces.stream().anyMatch(i -> is(i, wanted)));
    }

    /** Java that makes a simple value from a text, or null. */
    private static String from(Type type, String text) {
        return switch (type.getClassName()) {
            case "java.lang.String", "java.lang.Object", "java.lang.CharSequence" -> text;
            case "int", "java.lang.Integer" -> "Integer.parseInt(" + text + ")";
            case "long", "java.lang.Long" -> "Long.parseLong(" + text + ")";
            case "float", "java.lang.Float" -> "Float.parseFloat(" + text + ")";
            case "double", "java.lang.Double" -> "Double.parseDouble(" + text + ")";
            case "boolean", "java.lang.Boolean" -> "togo.web.Config.yes(" + text + ")";
            default -> null;
        };
    }

    private void begin() {
        for (String name : beans.keySet()) {
            var node = code.classes.get(name);
            boolean now = has(node.visibleAnnotations, "io/quarkus/runtime/Startup");
            for (var m : node.methods) {
                var types = Type.getArgumentTypes(m.desc);
                for (int i = 0; i < types.length; i++) {
                    if (has(parameter(m, i), OBSERVES)) {
                        switch (types[i].getClassName()) {
                            case "io.quarkus.runtime.StartupEvent" -> {
                                call("        ", node, m, beans.get(name) + "()", arguments(node, m, i, "new io.quarkus.runtime.StartupEvent()"));
                                now = false;
                            }
                            case "io.quarkus.runtime.ShutdownEvent" -> { } // the page is just closed
                            default -> problem(node, m, "Nobody in the browser tells it about " + types[i].getClassName());
                        }
                    }
                }
            }
            if (now) {
                out.append("        ").append(beans.get(name)).append("();\n");
            }
        }
    }

    // The page's sockets and questions

    private static final Pattern NAME = Pattern.compile("\\{\\s*([^:}\\s]+)\\s*(?::((?:[^{}]|\\{[^{}]*})*))?}");

    /** @return a regular expression, and the names of its groups */
    static List<String> path(String path) {
        var regex = new StringBuilder();
        var all = new ArrayList<String>();
        int from = 0;
        var m = NAME.matcher(path);
        while (m.find()) {
            regex.append(literally(path.substring(from, m.start()))).append("(").append(m.group(2) == null ? "[^/]+" : m.group(2).strip()).append(")");
            all.add(m.group(1));
            from = m.end();
        }
        regex.append(literally(path.substring(from)));
        all.addFirst("^" + regex + "$");
        return all;
    }

    /** So that Java and JavaScript both understand it. */
    private static String literally(String text) {
        return text.replaceAll("[.*+?^${}()|\\[\\]\\\\]", "\\\\$0");
    }

    private static String together(String... parts) {
        var all = new StringBuilder();
        for (String p : parts) {
            String s = p.replaceAll("^/+|/+$", "");
            if (!s.isEmpty()) {
                all.append('/').append(s);
            }
        }
        return all.isEmpty() ? "/" : all.toString();
    }

    private void endpoints() {
        var first = new ArrayList<String>();
        var second = new ArrayList<String>();
        for (String name : beans.keySet()) {
            var node = code.classes.get(name);
            var socket = Code.annotation(node.visibleAnnotations, SOCKET);
            if (socket != null) {
                first.add(socket(node, Code.text(socket, "path", "/")));
            }
            var root = Code.annotation(node.visibleAnnotations, "jakarta/ws/rs/Path");
            if (root != null) {
                for (var m : node.methods) {
                    for (String verb : VERBS) {
                        if (has(m.visibleAnnotations, "jakarta/ws/rs/" + verb)) {
                            second.add(answer(node, m, verb, together(Code.text(root, "value", ""), Code.text(Code.annotation(m.visibleAnnotations, "jakarta/ws/rs/Path"), "value", ""))));
                        }
                    }
                }
            }
        }
        out.append(String.join(", ", first)).append("), java.util.List.of(").append(String.join(", ", second));
    }

    private String names(List<String> path) {
        return path.stream().map(Wiring::quote).collect(java.util.stream.Collectors.joining(", "));
    }

    private String socket(ClassNode node, String path) {
        var regex = path(path);
        sockets.add(path);
        var text = new StringBuilder("new togo.web.Server.Socket(" + names(regex) + ") {\n");
        String catches = "";
        for (var m : node.methods) {
            if (has(m.visibleAnnotations, NEXT + "OnError")) {
                var types = Type.getArgumentTypes(m.desc);
                int which = -1;
                for (int i = 0; i < types.length; i++) {
                    which = types[i].getClassName().matches("java\\..*(Exception|Error|Throwable)") || code.has(types[i].getInternalName()) ? i : which;
                }
                if (which < 0) {
                    problem(node, m, "@OnError needs to say for which error");
                    continue;
                }
                catches += " catch (" + java(types[which]) + " error) {\n                " + send(node, m, "it." + m.name + "(" + arguments(node, m, which, "error", null) + ")") + "\n            }";
            }
        }
        for (var m : node.methods) {
            for (String when : List.of("OnOpen", "OnTextMessage", "OnBinaryMessage", "OnClose")) {
                var annotation = Code.annotation(m.visibleAnnotations, NEXT + when);
                if (annotation == null) {
                    continue;
                }
                if (Boolean.TRUE.equals(Code.value(annotation, "broadcast"))) {
                    problem(node, m, "broadcast = true does nothing in the browser");
                }
                if ((m.access & Opcodes.ACC_PRIVATE) != 0) {
                    problem(node, m, "The method is private, so that only Quarkus can call it. Make it visible in its package");
                    continue;
                }
                String signature = switch (when) {
                    case "OnOpen" -> "open(io.quarkus.websockets.next.WebSocketConnection from)";
                    case "OnClose" -> "close(io.quarkus.websockets.next.WebSocketConnection from, io.quarkus.websockets.next.CloseReason reason)";
                    case "OnTextMessage" -> "text(io.quarkus.websockets.next.WebSocketConnection from, String message)";
                    default -> "bytes(io.quarkus.websockets.next.WebSocketConnection from, byte[] message)";
                };
                String call = send(node, m, "it." + m.name + "(" + arguments(node, m, -1, null, when) + ")");
                text.append("            @Override\n            public void ").append(signature).append(" throws Throwable {\n                var it = ").append(beans.get(node.name)).append("();\n                ")
                        .append(catches.isEmpty() ? call : "try {\n                " + call + "\n            }" + catches).append("\n            }\n");
            }
        }
        return text + "        }";
    }

    /** What a method of a socket gets. */
    private String arguments(ClassNode node, MethodNode m, int special, String instead, String when) {
        var all = new ArrayList<String>();
        var types = Type.getArgumentTypes(m.desc);
        for (int i = 0; i < types.length; i++) {
            var named = Code.annotation(parameter(m, i), NEXT + "PathParam");
            String type = types[i].getClassName();
            if (i == special) {
                all.add(instead);
            } else if (named != null) {
                all.add("from.pathParam(" + quote(Code.text(named, "value", m.parameters == null ? "" : m.parameters.get(i).name)) + ")");
            } else if (type.equals("io.quarkus.websockets.next.WebSocketConnection")) {
                all.add("from");
            } else if (type.equals("io.quarkus.websockets.next.HandshakeRequest")) {
                all.add("from.handshakeRequest()");
            } else if (type.equals("io.quarkus.websockets.next.CloseReason") && "OnClose".equals(when)) {
                all.add("reason");
            } else if ("OnTextMessage".equals(when)) {
                all.add(type.equals("java.lang.String") ? "message" : read(node, m, types[i], null, "togo.web.Json.parse(message)"));
            } else if ("OnBinaryMessage".equals(when) && type.equals("byte[]")) {
                all.add("message");
            } else if ("OnBinaryMessage".equals(when) && type.equals("io.vertx.core.buffer.Buffer")) {
                all.add("io.vertx.core.buffer.Buffer.buffer(message)");
            } else {
                problem(node, m, "Nobody in the browser can give it a " + type);
                all.add("null");
            }
        }
        return String.join(", ", all);
    }

    /** What a method of a socket returns goes to the page. */
    private String send(ClassNode node, MethodNode m, String call) {
        String type = Type.getReturnType(m.desc).getClassName();
        return switch (type) {
            case "void" -> call + ";";
            case "byte[]", "io.vertx.core.buffer.Buffer" -> "{ var back = " + call + "; if (back != null) from.sendBinaryAndAwait(back); }";
            case "io.smallrye.mutiny.Uni" -> {
                String what = m.signature == null ? "" : m.signature.substring(m.signature.indexOf(')') + 1);
                yield what.contains("<Ljava/lang/Void;>") ? call + ".await().indefinitely();" : "{ Object back = " + call + ".await().indefinitely(); if (back instanceof io.vertx.core.buffer.Buffer b) from.sendBinaryAndAwait(b); else if (back instanceof String s) from.sendTextAndAwait(s); else if (back != null) from.sendTextAndAwait(togo.web.Json.write(back)); }";
            }
            case "io.smallrye.mutiny.Multi" -> {
                problem(node, m, "A Multi does nothing in the browser");
                yield "";
            }
            case "java.lang.String" -> "{ var back = " + call + "; if (back != null) from.sendTextAndAwait(back); }";
            default -> "{ var back = " + call + "; if (back != null) from.sendTextAndAwait(togo.web.Json.write(back)); }";
        };
    }

    private String answer(ClassNode node, MethodNode m, String verb, String path) {
        var regex = path(path);
        answers.add(new Answer(verb, regex.getFirst(), path));
        var made = Code.annotation(m.visibleAnnotations, "jakarta/ws/rs/Produces");
        made = made != null ? made : Code.annotation(node.visibleAnnotations, "jakarta/ws/rs/Produces");
        var all = new ArrayList<String>();
        var types = Type.getArgumentTypes(m.desc);
        for (int i = 0; i < types.length; i++) {
            var annotations = parameter(m, i);
            String name = m.parameters == null || i >= m.parameters.size() ? null : m.parameters.get(i).name, from = null;
            for (var a : annotations) {
                String kind = a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1), called = Code.text(a, "value", "");
                called = called.isEmpty() ? name : called;
                from = switch (kind) {
                    case "PathParam", "RestPath" -> "question.path(" + quote(called) + ")";
                    case "QueryParam", "RestQuery" -> "question.query(" + quote(called) + ")";
                    case "HeaderParam", "RestHeader" -> "question.header(" + quote(kind.equals("RestHeader") && called != null ? called.replaceAll("(?<=[a-z])(?=[A-Z])", "-") : called) + ")";
                    default -> from;
                };
            }
            if (from == null && name != null && regex.subList(1, regex.size()).contains(name)) {
                from = "question.path(" + quote(name) + ")";
            }
            if (from != null) {
                String otherwise = Code.text(Code.annotation(annotations, "jakarta/ws/rs/DefaultValue"), "value", null);
                boolean simple = types[i].getSort() < Type.ARRAY;
                String value = "togo.web.Server.or(" + from + ", " + quote(otherwise != null ? otherwise : simple ? types[i] == Type.BOOLEAN_TYPE ? "false" : "0" : null) + ")", it = from(types[i], simple || types[i].getClassName().equals("java.lang.String") ? value : "v");
                if (it == null) {
                    problem(node, m, "A parameter of a question can be a text, a number or a boolean, not a " + types[i].getClassName());
                    it = "null";
                } else if (!simple && !types[i].getClassName().equals("java.lang.String")) {
                    it = "togo.web.Server.perhaps(" + value + ", v -> " + it + ")";
                }
                all.add(it);
                continue;
            }
            if (!annotations.isEmpty() && annotations.stream().anyMatch(a -> a.desc.contains("jakarta/ws/rs/"))) {
                problem(node, m, "Nobody in the browser can give it a " + types[i].getClassName());
                all.add("null");
                continue;
            }
            all.add(switch (types[i].getClassName()) {
                case "java.lang.String" -> "question.text()";
                case "byte[]" -> "question.body";
                case "java.io.InputStream" -> "new java.io.ByteArrayInputStream(question.body)";
                default -> read(node, m, types[i], null, "togo.web.Json.parse(question.text())");
            });
        }
        if ((m.access & Opcodes.ACC_PRIVATE) != 0) {
            problem(node, m, "The method is private, so that only Quarkus can call it. Make it visible in its package");
            return "null";
        }
        String call = beans.get(node.name) + "()." + m.name + "(" + String.join(", ", all) + ")", type = Type.getReturnType(m.desc).getClassName();
        if (type.equals("io.smallrye.mutiny.Multi") || type.equals("java.util.concurrent.CompletionStage")) {
            problem(node, m, "An answer cannot be a " + type + " in the browser");
            call = "null";
        }
        String body = type.equals("void") ? call + ";\n                return null;" : "return " + call + (type.equals("io.smallrye.mutiny.Uni") ? ".await().indefinitely()" : "") + ";";
        return "new togo.web.Server.Answer(" + quote(verb) + ", " + quote(Code.text(made, "value", null)) + ", " + names(regex) + ") {\n            @Override\n            public Object to(togo.web.Server.Question question) throws Throwable {\n                " + body + "\n            }\n        }";
    }

    // JSON

    /** Java that makes an object from a part of some JSON. @param signature with the types of lists and maps, or null */
    private int names;

    private String read(ClassNode node, MethodNode m, Type type, String signature, String from) {
        String name = type.getClassName();
        switch (type.getSort()) {
            case Type.INT, Type.SHORT, Type.BYTE, Type.LONG, Type.FLOAT, Type.DOUBLE, Type.BOOLEAN -> {
                String way = switch (type.getSort()) {
                    case Type.LONG -> "asLong()";
                    case Type.FLOAT, Type.DOUBLE -> "asDouble()";
                    case Type.BOOLEAN -> "asBoolean()";
                    default -> "asInt()";
                };
                return "(" + name + ") togo.web.Json.part(" + from + ")." + way;
            }
            case Type.OBJECT -> {
                if (Set.of("java.util.List", "java.util.Collection", "java.util.Set", "java.util.Map").contains(name) && signature != null && signature.contains("<")) {
                    String inner = signature.substring(signature.indexOf('<') + 1, signature.lastIndexOf('>'));
                    boolean map = name.equals("java.util.Map");
                    if (map && inner.startsWith("Ljava/lang/String;")) {
                        inner = inner.substring("Ljava/lang/String;".length());
                    } else if (map) {
                        break;
                    }
                    if (inner.startsWith("+") || inner.startsWith("-")) {
                        inner = inner.substring(1);
                    }
                    if (!inner.startsWith("L") && !inner.startsWith("[")) {
                        break;
                    }
                    var part = Type.getType(inner.replaceAll("<.*>", ""));
                    String one = "n" + ++names;
                    String each = read(node, m, part, inner, one);
                    if (each == null) {
                        return null;
                    }
                    String all = "togo.web.Json." + (map ? "map" : "list") + "(" + from + ", " + one + " -> " + each + ")";
                    return name.equals("java.util.Set") ? "togo.web.Json.set(" + all + ")" : all;
                }
                var mine = code.classes.get(type.getInternalName());
                if (mine != null && (mine.access & Opcodes.ACC_ENUM) != 0) {
                    return "togo.web.Json.choice(" + from + ", " + java(type) + ".values())";
                }
                if (mine != null && m != null) {
                    want(mine.name);
                }
                if (mine != null && "java/lang/Record".equals(mine.superName) || Set.of("java.lang.String", "java.lang.Integer", "java.lang.Long", "java.lang.Double", "java.lang.Float", "java.lang.Boolean", "java.lang.Object", "java.util.Map", "java.util.List").contains(name) || support.place(type.getInternalName()).equals("tools/jackson/databind/JsonNode")) {
                    return "togo.web.Json.read(" + from + ", " + java(type) + ".class)";
                }
            }
            case Type.ARRAY -> {
                if (Set.of("int[]", "long[]", "float[]", "double[]", "boolean[]", "byte[]").contains(name)) {
                    return "togo.web.Json.read(" + from + ", " + name + ".class)";
                }
                var part = Type.getType(type.getDescriptor().substring(1));
                if (part.getSort() == Type.ARRAY || part.getSort() == Type.OBJECT) {
                    String one = "n" + ++names;
                    String each = read(node, m, part, signature == null ? null : signature.substring(1), one);
                    return each == null ? null : "togo.web.Json.array(" + from + ", " + one + " -> " + each + ", " + java(type) + "::new)";
                }
            }
            default -> { }
        }
        if (m != null) {
            problem(node, m, "A " + name + " cannot be read from JSON here. Records, texts, numbers, lists and maps can");
        }
        return null;
    }

    /** The records that the demo reads from JSON, not only writes. */
    private final Set<String> wanted = new java.util.HashSet<>();

    private void want(String name) {
        var node = code.classes.get(name);
        if (node != null && node.recordComponents != null && wanted.add(name)) {
            for (var part : node.recordComponents) {
                var names = Pattern.compile("L([^;<]+)").matcher(part.signature == null ? part.descriptor : part.signature);
                while (names.find()) {
                    want(names.group(1));
                }
            }
        }
    }

    /** Which classes the demo hands to Jackson, as in readValue(text, Data.class). */
    private void wanted() {
        for (var node : code.classes.values()) {
            for (var m : node.methods) {
                boolean reads = false;
                var types = new ArrayList<String>();
                for (var i : m.instructions) {
                    reads |= i instanceof MethodInsnNode c && Set.of("readValue", "treeToValue", "convertValue").contains(c.name);
                    if (i instanceof LdcInsnNode l && l.cst instanceof Type t && t.getSort() >= Type.ARRAY) {
                        types.add((t.getSort() == Type.ARRAY ? t.getElementType() : t).getInternalName());
                    }
                }
                if (reads) {
                    types.forEach(this::want);
                }
            }
        }
    }

    /** How a record looks as JSON. */
    private void shape(ClassNode node) {
        String type = code.source(node.name);
        if (type.matches(".*\\.\\d.*") || node.innerClasses.stream().anyMatch(i -> i.name.equals(node.name) && i.outerName == null)) {
            return; // inside of a method: nobody can name it
        }
        if (node.recordComponents.stream().map(c -> Type.getType(c.descriptor)).map(t -> t.getSort() == Type.ARRAY ? t.getElementType() : t).anyMatch(t -> t.getSort() == Type.OBJECT && !support.has(t.getInternalName()))) {
            return; // a part of it does not exist here, so nobody can make one
        }
        var write = new StringBuilder();
        var read = new ArrayList<String>();
        for (var part : node.recordComponents) {
            String name = part.name;
            for (var f : node.fields) {
                name = f.name.equals(part.name) ? Code.text(Code.annotation(f.visibleAnnotations, "com/fasterxml/jackson/annotation/JsonProperty"), "value", name) : name;
            }
            write.append(".put(").append(quote(name)).append(", r.").append(part.name).append("())");
            String how = read(node, null, Type.getType(part.descriptor), part.signature, "j.get(" + quote(name) + ")");
            read.add(how);
            if (how == null && wanted.contains(node.name)) {
                problem(node, null, "Its " + part.name + ", a " + Type.getType(part.descriptor).getClassName() + ", cannot be read from JSON here. Records, texts, numbers, lists, arrays and maps can");
            }
        }
        for (var m : node.methods) { // Jackson takes these for parts too
            if (m.desc.startsWith("()") && !m.desc.endsWith("V") && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0 && (m.access & Opcodes.ACC_PUBLIC) != 0 && Pattern.matches("get[A-Z].*|is[A-Z].*", m.name) && !m.name.equals("getClass") && node.recordComponents.stream().noneMatch(c -> c.name.equals(m.name))) {
                String name = m.name.replaceFirst("^(get|is)", "");
                write.append(".put(").append(quote(Character.toLowerCase(name.charAt(0)) + name.substring(1))).append(", r.").append(m.name).append("())");
            }
        }
        out.append("        togo.web.Json.shape(").append(type).append(".class, (r, o) -> ").append(write.isEmpty() ? "{ }" : "o" + write).append(", j -> ")
                .append(read.contains(null) ? "togo.web.Json.never(" + quote(type) + ")" : "new " + type + "(" + String.join(", ", read) + ")").append(");\n");
    }
}
