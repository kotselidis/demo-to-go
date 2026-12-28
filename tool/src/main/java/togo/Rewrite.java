package togo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Makes the classes of a demo fit for the browser. The sources stay as they are. */
final class Rewrite {

    private final Code code;
    private final Support support;
    private final Map<MethodNode, Gaps.Gap> gaps;

    Rewrite(Code code, Support support, Map<MethodNode, Gaps.Gap> gaps) {
        this.code = code;
        this.support = support;
        this.gaps = gaps;
    }

    void to(Path folder) throws IOException {
        for (var node : code.classes.values()) {
            var copy = new ClassNode();
            var from = new ClassNode();
            node.accept(from);
            // the copy has the same methods in the same order
            for (int i = 0; i < from.methods.size(); i++) {
                method(from, from.methods.get(i), node.methods.get(i));
            }
            open(from);
            if (!support.has(from.superName)) { // nobody can make one of these any more, but others may still name the class
                from.superName = "java/lang/Object";
            }
            from.interfaces.removeIf(n -> !support.has(n));
            from.accept(new ClassRemapper(copy, support.remapper()));
            var out = new ClassWriter(0);
            copy.accept(out);
            var file = folder.resolve(copy.name + ".class");
            Files.createDirectories(file.getParent());
            Files.write(file, out.toByteArray());
        }
    }

    /** The wiring is in another package, so it has to see what it calls. Private methods stay private, because nobody may override them. */
    private static void open(ClassNode node) {
        node.access = open(node.access);
        node.methods.forEach(m -> m.access = m.name.equals("<init>") || (m.access & Opcodes.ACC_PRIVATE) == 0 ? m.name.equals("<clinit>") ? m.access : open(m.access) : m.access);
        node.fields.forEach(f -> f.access = open(f.access));
        node.innerClasses.forEach(i -> i.access = open(i.access));
    }

    private static int open(int access) {
        return access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
    }

    private void method(ClassNode node, MethodNode method, MethodNode original) {
        var gap = gaps.get(original);
        if (gap == null && Kernels.only(node, method) && (method.access & Opcodes.ACC_ABSTRACT) == 0) {
            because(method, Code.where(node, method.name), "it is a kernel for the graphics card");
        } else if (gap != null) {
            because(method, gap.where(), gap.why());
        }
        for (var i : method.instructions.toArray()) {
            if (i instanceof InvokeDynamicInsnNode d) {
                Handle kernel = Kernels.handle(d);
                if (kernel != null) {
                    var with = new InsnList();
                    with.add(new LdcInsnNode(Kernels.name(code, kernel)));
                    with.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "togo/web/Kernel", "of", "(Ljava/lang/String;)Ltogo/web/Kernel;"));
                    method.instructions.insert(i, with);
                    method.instructions.remove(i);
                } else {
                    for (int n = 0; n < d.bsmArgs.length; n++) {
                        if (d.bsmArgs[n] instanceof Handle h && h.getTag() >= Opcodes.H_INVOKEVIRTUAL && h.getTag() != Opcodes.H_NEWINVOKESPECIAL) {
                            var patch = support.patch(h.getOwner(), h.getName(), h.getDesc(), h.getTag() == Opcodes.H_INVOKESTATIC);
                            if (patch != null) {
                                d.bsmArgs[n] = new Handle(Opcodes.H_INVOKESTATIC, patch.owner(), patch.name(), patch.desc(), false);
                            }
                        }
                    }
                }
            } else if (i instanceof MethodInsnNode m && !m.name.equals("<init>")) {
                var patch = support.patch(m.owner, m.name, m.desc, m.getOpcode() == Opcodes.INVOKESTATIC);
                if (patch != null) {
                    method.instructions.set(m, new MethodInsnNode(Opcodes.INVOKESTATIC, patch.owner(), patch.name(), patch.desc(), false));
                }
            }
        }
    }

    /** Whoever calls this method learns why it does not work. */
    private static void because(MethodNode method, String where, String why) {
        method.access &= ~Opcodes.ACC_NATIVE;
        if ((method.access & Opcodes.ACC_ABSTRACT) != 0) {
            return;
        }
        method.instructions.clear();
        method.tryCatchBlocks = List.of();
        method.localVariables = null;
        method.visibleLocalVariableAnnotations = null;
        method.invisibleLocalVariableAnnotations = null;
        method.instructions.add(new LdcInsnNode(where));
        method.instructions.add(new LdcInsnNode(why));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "togo/web/NotInBrowser", "because", "(Ljava/lang/String;Ljava/lang/String;)Ltogo/web/NotInBrowser;"));
        method.instructions.add(new InsnNode(Opcodes.ATHROW));
        method.maxStack = Math.max(method.maxStack, 2);
    }
}
