package togo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Finds the methods of a demo that need something the browser does not have. */
public final class Gaps {

    /** @param what is missing, such as jdk.incubator.vector.IntVector @param place such as Hunt.java:43 */
    public record Gap(ClassNode node, MethodNode method, List<String> what, String place) {

        String where() {
            return Code.where(node, method.name);
        }

        String why() {
            return "it needs " + String.join(", ", what.size() > 3 ? what.subList(0, 3) : what) + (what.size() > 3 ? " and " + (what.size() - 3) + " more" : "");
        }
    }

    private static final Set<String> BOOTSTRAPS = Set.of("java/lang/invoke/LambdaMetafactory", "java/lang/invoke/StringConcatFactory", "java/lang/runtime/ObjectMethods", "java/lang/runtime/SwitchBootstraps");

    private final Code code;
    private final Support support;
    public final Map<MethodNode, Gap> gaps = new HashMap<>();
    /** Classes that come from something that is missing. Nobody can make one of them. */
    public final Set<String> broken = new HashSet<>();
    public final List<Problem> notes = new ArrayList<>();

    public Gaps(Code code, Support support) {
        this.code = code;
        this.support = support;
        for (var node : code.classes.values()) {
            if (!support.has(node.superName) || node.interfaces.stream().anyMatch(i -> !support.has(i))) {
                broken.add(node.name);
            }
        }
        for (var node : code.classes.values()) {
            for (var method : node.methods) {
                if (!Kernels.only(node, method)) {
                    look(node, method);
                }
            }
        }
    }

    private void look(ClassNode node, MethodNode method) {
        var missing = new LinkedHashSet<String>();
        AbstractInsnNode first = null;
        if (broken.contains(node.name) && (method.access & Opcodes.ACC_STATIC) == 0) {
            if (!support.has(node.superName)) {
                missing.add(Code.dots(node.superName));
            }
            node.interfaces.stream().filter(i -> !support.has(i)).forEach(i -> missing.add(Code.dots(i)));
        }
        for (var i : method.instructions) {
            int before = missing.size();
            switch (i) {
                case MethodInsnNode m -> method(m.owner, m.name, m.desc, m.getOpcode() == Opcodes.INVOKESTATIC, missing);
                case FieldInsnNode f -> {
                    if (!support.has(f.owner)) {
                        missing.add(Code.dots(f.owner));
                    } else if (!support.hasField(f.owner, f.name, f.desc)) {
                        missing.add(Code.dots(f.owner) + "." + f.name);
                    }
                }
                case TypeInsnNode t -> type(t.desc, missing);
                case LdcInsnNode l when l.cst instanceof Type t && t.getSort() == Type.OBJECT -> type(t.getInternalName(), missing);
                case InvokeDynamicInsnNode d -> {
                    if (Kernels.handle(d) != null) {
                        continue;
                    }
                    if (!BOOTSTRAPS.contains(d.bsm.getOwner())) {
                        missing.add(Code.dots(d.bsm.getOwner()));
                    }
                    for (var a : d.bsmArgs) {
                        if (a instanceof Handle h && h.getTag() >= Opcodes.H_INVOKEVIRTUAL) {
                            method(h.getOwner(), h.getName(), h.getDesc(), h.getTag() == Opcodes.H_INVOKESTATIC, missing);
                        }
                    }
                }
                default -> { }
            }
            if (first == null && missing.size() > before) {
                first = i;
            }
            note(node, method, i);
        }
        for (var t : method.tryCatchBlocks) {
            if (t.type != null) {
                type(t.type, missing);
            }
        }
        if (!missing.isEmpty()) {
            gaps.put(method, new Gap(node, method, List.copyOf(missing), Code.place(node, first == null ? Code.line(method) : Code.line(first))));
        }
    }

    private void type(String name, Set<String> missing) {
        if (!support.has(name)) {
            missing.add(Code.dots(name.replaceAll("^\\[+L?|;$", "")));
        }
    }

    private void method(String owner, String name, String desc, boolean isStatic, Set<String> missing) {
        if (!owner.startsWith("[") && !support.has(owner) && support.patch(owner, name, desc, isStatic) == null) {
            missing.add(Code.dots(owner));
        } else if (!support.hasMethod(owner, name, desc, isStatic)) {
            missing.add(Code.dots(owner) + (name.equals("<init>") ? " made from " + desc.substring(1, desc.indexOf(')')) : "." + name));
        }
    }

    /** What is there, but not the same as on a server. */
    private void note(ClassNode node, MethodNode method, AbstractInsnNode i) {
        if (i instanceof MethodInsnNode m) {
            String text = null;
            if (m.owner.equals("java/net/http/HttpClient") && m.name.startsWith("send")) {
                text = "asks another server. The browser allows that only if the other server allows pages to ask it (CORS)";
            } else if (m.owner.equals("java/nio/file/Files") && (m.name.startsWith("read") || m.name.startsWith("newInputStream") || m.name.equals("lines") || m.name.equals("walk") || m.name.equals("list"))) {
                text = "reads files. The disk of the browser is empty at the start, and forgotten at the end";
            }
            if (text != null) {
                notes.add(new Problem(Problem.Kind.NOTE, Code.where(node, method.name), Code.place(node, Code.line(i)), text));
            }
        }
    }
}
