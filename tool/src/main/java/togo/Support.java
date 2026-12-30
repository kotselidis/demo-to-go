package togo;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;
import org.teavm.model.FieldReference;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodReference;
import org.teavm.model.ReferenceCache;
import org.teavm.parsing.ClasspathClassHolderSource;

/**
 * Knows what Java finds in the browser. There are four sources: the demo itself; the runtime of this project, which has browser versions of TornadoVM's API and of
 * the parts of Quarkus that demos use; its replacements for parts of the JDK, in packages that begin with togo; and TeaVM, which brings the rest of the JDK.
 */
public final class Support {

    private static final String PATCH = "togo/patch/";
    /** The JDK's own classes that TeaVM can compile, where it has no version of its own. */
    private static final Pattern PLAIN = Pattern.compile("java/(lang|lang/runtime|lang/ref|lang/invoke|lang/annotation|util|util/function|util/stream|util/regex|util/random|util/zip|util/concurrent(/atomic)?|time(/\\w+)?|text|math|io|nio|nio/charset|nio/file(/attribute)?|net|security)/[^/]+");
    /** Of these, TeaVM has only what it brings itself. */
    private static final Pattern OWN = Pattern.compile("java/(util/concurrent(/atomic)?|net|security|nio|lang/ref|lang/invoke)/[^/]+");
    private static final Set<String> NEVER = Set.of("java/lang/Process", "java/lang/ProcessBuilder", "java/lang/ProcessHandle", "java/lang/ProcessBuilder$Redirect", "java/lang/ProcessHandle$Info", "java/lang/Module", "java/lang/ModuleLayer", "java/lang/StackWalker", "java/util/ServiceLoader");
    private static final Set<String> SMALL = Set.of("java/util/concurrent/ThreadFactory", "java/util/concurrent/RejectedExecutionException", "java/util/concurrent/TimeoutException", "java/util/concurrent/CompletionException", "java/util/concurrent/BrokenBarrierException", "java/lang/invoke/LambdaMetafactory", "java/lang/invoke/StringConcatFactory",
            "java/security/InvalidKeyException", "java/nio/BufferUnderflowException", "java/nio/BufferOverflowException");

    /** Finds what is on the classpath, and the JDK's own classes too: inside of Maven, only getResource knows them, and TeaVM asks getResources. */
    static final ClassLoader LOADER = new ClassLoader(Support.class.getClassLoader()) {
        @Override
        public java.util.Enumeration<java.net.URL> getResources(String name) throws IOException {
            var all = getParent().getResources(name);
            var one = all.hasMoreElements() || !name.startsWith("java/") ? null : getResource(name);
            return one == null ? all : java.util.Collections.enumeration(Set.of(one));
        }
    };

    private final Code code;
    private final ClasspathClassHolderSource teavm = new ClasspathClassHolderSource(new org.teavm.parsing.ClasspathResourceProvider(LOADER), new ReferenceCache(), LOADER);
    private final Map<String, ClassNode> runtime = new HashMap<>();
    private final Map<String, String> places = new HashMap<>();

    public Support(Code code) {
        this.code = code;
    }

    private static boolean exists(String name) {
        return LOADER.getResource(name + ".class") != null;
    }

    private ClassNode runtime(String name) {
        return runtime.computeIfAbsent(name, n -> {
            try (InputStream in = LOADER.getResourceAsStream(n + ".class")) {
                if (in == null) {
                    return null;
                }
                var node = new ClassNode();
                new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
                return node;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    /** Where a class of the JDK is in the browser: often under its own name, sometimes under togo. */
    public String place(String name) {
        return places.computeIfAbsent(name, n -> {
            if (n.startsWith("java")) {
                if (exists("togo/" + n)) {
                    return "togo/" + n;
                }
                if (n.contains("$") && exists("togo/" + n.replace('$', '_'))) {
                    return "togo/" + n.replace('$', '_');
                }
            }
            return n.startsWith("com/fasterxml/jackson/") ? "tools" + n.substring("com/fasterxml".length()) : n;
        });
    }

    public Remapper remapper() {
        return new Remapper(Opcodes.ASM9) {
            @Override
            public String map(String name) {
                return place(name);
            }
        };
    }

    /** @return whether there is such a class */
    public boolean has(String name) {
        while (name.startsWith("[")) {
            name = name.substring(1);
            if (name.length() == 1) {
                return true;
            }
            if (name.startsWith("L")) {
                name = name.substring(1, name.length() - 1);
            }
        }
        if (code.has(name) || !place(name).equals(name) && exists(place(name))) {
            return true;
        }
        if (!name.startsWith("java/")) {
            return ours(name);
        }
        if (NEVER.contains(name) || !PLAIN.matcher(name).matches()) {
            return false;
        }
        if (OWN.matcher(name).matches() && !SMALL.contains(name) && !teavmHas(name)) {
            return false;
        }
        return teavm.get(Code.dots(name)) != null;
    }

    /** In the runtime of this project, under the name that the demo uses. The tool's own libraries do not count. */
    private static boolean ours(String name) {
        return (name.startsWith("uk/ac/manchester/tornado/") || name.startsWith("io/") || name.startsWith("org/jboss/logging/") || name.startsWith("jakarta/") || name.startsWith("tools/jackson/") || name.startsWith("togo/web/")) && exists(name);
    }

    private static boolean teavmHas(String name) {
        int slash = name.lastIndexOf('/');
        String top = name.substring(slash + 1), rest = "";
        if (top.contains("$")) {
            rest = top.substring(top.indexOf('$'));
            top = top.substring(0, top.indexOf('$'));
        }
        return exists("org/teavm/classlib/" + name.substring(0, slash + 1) + "T" + top) || exists("org/teavm/classlib/" + name.substring(0, slash + 1) + top) && rest.isEmpty();
    }

    /** @return the method that does it instead, with the object as its first argument, or null */
    public Patch patch(String owner, String name, String desc, boolean isStatic) {
        var node = owner.startsWith("java/") ? runtime(PATCH + owner) : null;
        if (node == null && owner.startsWith("java/")) {
            node = runtime(PATCH + owner + "_");
        }
        if (node == null) {
            return null;
        }
        String wanted = remapper().mapMethodDesc(isStatic ? desc : "(L" + owner + ";" + desc.substring(1));
        for (var m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(wanted)) {
                return new Patch(node.name, name, wanted);
            }
        }
        return null;
    }

    public record Patch(String owner, String name, String desc) {
    }

    public boolean hasMethod(String owner, String name, String desc, boolean isStatic) {
        if (owner.startsWith("[")) {
            return has(owner);
        }
        if (patch(owner, name, desc, isStatic) != null) {
            return true;
        }
        if (!has(owner)) {
            return false;
        }
        String place = place(owner);
        if (code.has(owner) || place.startsWith("togo/") || !place.startsWith("java/")) {
            return find(place, name, remapper().mapMethodDesc(desc), true);
        }
        return teavm.resolve(new MethodReference(Code.dots(owner), MethodDescriptor.parse(name + desc))) != null;
    }

    public boolean hasField(String owner, String name, String desc) {
        if (owner.equals("java/lang/System") && Set.of("in", "out", "err").contains(name)) {
            return true;
        }
        if (!has(owner)) {
            return false;
        }
        String place = place(owner);
        if (code.has(owner) || place.startsWith("togo/") || !place.startsWith("java/")) {
            return find(place, name, remapper().mapDesc(desc), false);
        }
        return teavm.resolve(new FieldReference(Code.dots(owner), name)) != null;
    }

    /** Looks in a class and in those that it comes from. */
    private boolean find(String owner, String name, String desc, boolean method) {
        var mine = code.classes.get(owner);
        if (mine == null && owner.startsWith("java/")) {
            return method ? teavm.resolve(new MethodReference(Code.dots(owner), MethodDescriptor.parse(name + desc))) != null : teavm.resolve(new FieldReference(Code.dots(owner), name)) != null;
        }
        var node = mine != null ? mine : runtime(owner);
        if (node == null) {
            return false;
        }
        var map = remapper();
        if (method ? node.methods.stream().anyMatch(m -> m.name.equals(name) && map.mapMethodDesc(m.desc).equals(desc)) : node.fields.stream().anyMatch(f -> f.name.equals(name) && map.mapDesc(f.desc).equals(desc))) {
            return true;
        }
        if (name.equals("<init>")) {
            return false;
        }
        if (node.superName != null && find(place(node.superName), name, desc, method)) {
            return true;
        }
        for (var i : node.interfaces) {
            if (find(place(i), name, desc, method)) {
                return true;
            }
        }
        return false;
    }
}
