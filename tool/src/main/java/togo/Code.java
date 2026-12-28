package togo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodNode;

/** The compiled classes of a demo, by names such as demo/baby/Room. */
public final class Code {

    public final Path folder;
    public final Map<String, ClassNode> classes = new TreeMap<>();

    private Code(Path folder) {
        this.folder = folder;
    }

    public static Code read(Path folder) {
        var code = new Code(folder);
        try (var all = Files.walk(folder)) {
            for (var file : all.filter(f -> f.toString().endsWith(".class")).toList()) {
                var node = new ClassNode();
                new ClassReader(Files.readAllBytes(file)).accept(node, 0);
                code.classes.put(node.name, node);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return code;
    }

    public boolean has(String name) {
        return classes.containsKey(name);
    }

    public static String dots(String name) {
        return name.replace('/', '.');
    }

    /** As Java writes it: demo.baby.Machines.Frame. */
    public String source(String name) {
        var node = classes.get(name);
        if (node != null) {
            for (var inner : node.innerClasses) {
                if (inner.name.equals(name) && inner.outerName != null && inner.innerName != null) {
                    return source(inner.outerName) + "." + inner.innerName;
                }
            }
        }
        return dots(name);
    }

    public static AnnotationNode annotation(List<AnnotationNode> all, String name) {
        if (all != null) {
            for (var a : all) {
                if (a.desc.equals("L" + name + ";")) {
                    return a;
                }
            }
        }
        return null;
    }

    public static Object value(AnnotationNode annotation, String name) {
        if (annotation != null && annotation.values != null) {
            for (int i = 0; i < annotation.values.size(); i += 2) {
                if (annotation.values.get(i).equals(name)) {
                    return annotation.values.get(i + 1);
                }
            }
        }
        return null;
    }

    public static String text(AnnotationNode annotation, String name, String otherwise) {
        var value = value(annotation, name);
        return value instanceof String s ? s : value instanceof List<?> l && !l.isEmpty() ? String.valueOf(l.getFirst()) : otherwise;
    }

    /** The line of the source that an instruction comes from, or 0. */
    public static int line(AbstractInsnNode at) {
        for (var i = at; i != null; i = i.getPrevious()) {
            if (i instanceof LineNumberNode l) {
                return l.line;
            }
        }
        return 0;
    }

    public static int line(MethodNode method) {
        for (var i : method.instructions) {
            if (i instanceof LineNumberNode l) {
                return l.line;
            }
        }
        return 0;
    }

    public static String place(ClassNode node, int line) {
        return (node.sourceFile == null ? dots(node.name) : node.sourceFile) + (line > 0 ? ":" + line : "");
    }

    /** Such as demo.baby.Room.frame. What the compiler made out of a lambda belongs to its method. */
    public static String where(ClassNode node, String method) {
        String name = dots(node.name).replaceAll("\\$\\d+$", "").replace('$', '.');
        if (method.startsWith("lambda$")) {
            method = method.substring(7, method.lastIndexOf('$'));
        }
        return name + switch (method) {
            case "<init>", "new" -> "";
            case "<clinit>", "static" -> "";
            default -> "." + method;
        };
    }
}
