package togo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The methods of a demo that run on the graphics card, and the WGSL that TornadoVM makes from them. */
public final class Kernels {

    static final String TASK = "Luk/ac/manchester/tornado/api/common/TornadoFunctions$Task";
    static final String CONTEXT = "Luk/ac/manchester/tornado/api/KernelContext;";
    /** The least that every browser with WebGPU allows. More arrays than this share their memory. */
    static final int ARRAYS = 8;

    /** @param name of its WGSL @param used where a TaskGraph names it, such as Wall.java:88 */
    public record Kernel(String name, String owner, String method, String desc, List<String> used) {
    }

    /** @param wgsl null if TornadoVM could not make it */
    public record Made(Kernel kernel, String wgsl, List<Problem> problems) {
    }

    private Kernels() {
    }

    /** @return the kernel that a method reference such as Eye::draw stands for, or null if it is something else */
    static Handle handle(InvokeDynamicInsnNode i) {
        return Type.getReturnType(i.desc).getDescriptor().startsWith(TASK) && i.bsmArgs.length > 1 && i.bsmArgs[1] instanceof Handle h ? h : null;
    }

    public static List<Kernel> find(Code code) {
        var all = new TreeMap<String, Kernel>();
        for (var node : code.classes.values()) {
            for (var method : node.methods) {
                for (var i : method.instructions) {
                    if (i instanceof InvokeDynamicInsnNode d && handle(d) != null) {
                        var h = handle(d);
                        String name = name(code, h);
                        all.computeIfAbsent(name, n -> new Kernel(n, h.getOwner(), h.getName(), h.getDesc(), new ArrayList<>())).used.add(Code.place(node, Code.line(d)));
                    }
                }
            }
        }
        return List.copyOf(all.values());
    }

    /** Such as demo.baby.Machines.run. Methods with the same name get a number. */
    static String name(Code code, Handle h) {
        String name = Code.dots(h.getOwner()) + "." + h.getName();
        var node = code.classes.get(h.getOwner());
        if (node == null) {
            return name;
        }
        var same = node.methods.stream().filter(m -> m.name.equals(h.getName())).map(m -> m.desc).toList();
        return same.size() < 2 ? name : name + "-" + (same.indexOf(h.getDesc()) + 1);
    }

    /** What a kernel is made of: its class files' methods, so that one can see whether it has changed. */
    public static Set<MethodNode> parts(Code code, Kernel kernel) {
        var seen = new java.util.LinkedHashSet<MethodNode>();
        follow(code, kernel.owner, kernel.method, kernel.desc, seen);
        return seen;
    }

    private static void follow(Code code, String owner, String name, String desc, Set<MethodNode> seen) {
        var node = code.classes.get(owner);
        if (node == null) {
            return;
        }
        for (var m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(desc) && seen.add(m)) {
                for (var i : m.instructions) {
                    if (i instanceof MethodInsnNode call) {
                        follow(code, call.owner, call.name, call.desc, seen);
                    }
                }
            }
        }
    }

    /** Lets TornadoVM's compiler write the WGSL. @param tornado the folder of a TornadoVM with the WebGPU backend */
    public static List<Made> emit(Code code, List<Kernel> kernels, Path tornado) {
        if (kernels.isEmpty()) {
            return List.of();
        }
        var tc = tornado.resolve("bin").resolve("tc");
        if (!Files.isExecutable(tc)) {
            throw new Problem.Stop("There is no TornadoVM compiler at " + tc + ". TORNADOVM_HOME has to be a TornadoVM that was built with BACKEND=webgpu");
        }
        try (var pool = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() / 2))) {
            var work = kernels.stream().<Callable<Made>>map(k -> () -> emit(code, k, tc)).toList();
            var all = new ArrayList<Made>();
            for (var f : pool.invokeAll(work)) {
                all.add(f.get());
            }
            return all;
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Problem.Stop stop) {
                throw stop;
            }
            throw new IllegalStateException(e.getCause());
        }
    }

    private static Made emit(Code code, Kernel kernel, Path tc) throws IOException, InterruptedException {
        var problems = new ArrayList<Problem>();
        var node = code.classes.get(kernel.owner);
        String where = Code.dots(kernel.owner) + "." + kernel.method, place = kernel.used.getFirst();
        if (node == null) {
            problems.add(new Problem(Problem.Kind.CHANGE, where, place, "The kernel is not in the demo itself"));
            return new Made(kernel, null, problems);
        }
        var method = node.methods.stream().filter(m -> m.name.equals(kernel.method) && m.desc.equals(kernel.desc)).findFirst().orElseThrow();
        place = Code.place(node, Code.line(method));
        String folder = code.folder.toString(), name = kernel.method;
        Path other = null;
        try {
            if (node.methods.stream().filter(m -> m.name.equals(kernel.method)).count() > 1 || name.contains("$")) { // the compiler finds a method only by its name, so this one gets its own
                other = Files.createTempDirectory("togo");
                name = "togoKernel";
                var file = other.resolve(kernel.owner + ".class");
                Files.createDirectories(file.getParent());
                Files.write(file, renamed(Files.readAllBytes(code.folder.resolve(kernel.owner + ".class")), kernel, name));
                folder = other + java.io.File.pathSeparator + folder;
            }
            var process = new ProcessBuilder(tc.toString(), "emit", "--target", "webgpu", "--cp", folder, Code.dots(kernel.owner), name);
            process.environment().put("TORNADOVM_HOME", tc.getParent().getParent().toString());
            var errors = Files.createTempFile("togo", ".txt");
            process.redirectError(errors.toFile());
            var running = process.start();
            running.getOutputStream().close();
            String wgsl = new String(running.getInputStream().readAllBytes());
            int status = running.waitFor();
            String said = Files.readString(errors).strip();
            Files.delete(errors);
            if (said.contains("--target takes")) {
                throw new Problem.Stop("The TornadoVM at " + tc.getParent().getParent() + " knows no WebGPU. TORNADOVM_HOME has to be one that was built with BACKEND=webgpu");
            }
            if (status != 0 || !wgsl.contains("@compute")) {
                problems.add(new Problem(Problem.Kind.CHANGE, where, place, "TornadoVM makes no WGSL from this kernel: " + said.lines().filter(l -> l.contains("TC-") || l.contains("rror")).findFirst().orElse(said.lines().findFirst().orElse("it says nothing"))));
                return new Made(kernel, null, problems);
            }
            problems.addAll(look(code, kernel, wgsl, where, place));
            return new Made(kernel, wgsl, problems);
        } finally {
            if (other != null) {
                Project.delete(other);
            }
        }
    }

    private static byte[] renamed(byte[] from, Kernel kernel, String name) {
        var out = new ClassWriter(0);
        new ClassReader(from).accept(new ClassVisitor(Opcodes.ASM9, out) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                boolean it = method.equals(kernel.method) && desc.equals(kernel.desc);
                return super.visitMethod(it ? access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC) : access, it ? name : method, desc, signature, exceptions);
            }
        }, 0);
        return out.toByteArray();
    }

    private static final Pattern WIDE = Pattern.compile("\\b(i64|u64|f64)\\b"), ARRAY = Pattern.compile("@binding\\(\\d+\\) var<storage");

    /** What browsers do not accept, although TornadoVM writes it. */
    static List<Problem> look(Code code, Kernel kernel, String wgsl, String where, String place) {
        var problems = new ArrayList<Problem>();
        var wide = new HashSet<String>();
        for (var m = WIDE.matcher(wgsl); m.find();) {
            wide.add(m.group());
        }
        if (!wide.isEmpty()) {
            boolean doubles = wide.contains("f64");
            problems.add(new Problem(Problem.Kind.CHANGE, where, wideLine(code, kernel, doubles, place), "The kernel calculates with " + (doubles ? "double" : "long") + ", and WebGPU has no numbers of 64 bits. It needs " + (doubles ? "float" : "int")));
        }
        if (wgsl.contains("tc_atomics")) {
            problems.add(new Problem(Problem.Kind.CHANGE, where, place, "The kernel gets an AtomicInteger. Use an IntArray and KernelContext.atomicAdd"));
        }
        int arrays = (int) ARRAY.matcher(wgsl).results().count();
        if (arrays > ARRAYS) {
            problems.add(new Problem(Problem.Kind.NOTE, where, place, "The kernel gets " + arrays + " arrays, and some browsers allow only " + ARRAYS + ". Where that is so, the smallest of them share their memory"));
        }
        return problems;
    }

    private static String wideLine(Code code, Kernel kernel, boolean doubles, String otherwise) {
        for (var node : code.classes.values()) {
            for (var m : node.methods) {
                if (parts(code, kernel).contains(m)) {
                    for (var i : m.instructions) {
                        int op = i.getOpcode();
                        boolean wide = doubles ? op == Opcodes.F2D || op == Opcodes.I2D || op >= Opcodes.DCONST_0 && op <= Opcodes.DCONST_1 || op == Opcodes.DLOAD || op == Opcodes.DMUL || op == Opcodes.DADD
                                : op == Opcodes.I2L || op == Opcodes.F2L || op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1 || op == Opcodes.LLOAD || op == Opcodes.LMUL || op == Opcodes.LADD || op == Opcodes.LAND;
                        if (wide || i instanceof MethodInsnNode call && Type.getReturnType(call.desc).getSort() == (doubles ? Type.DOUBLE : Type.LONG)) {
                            return Code.place(node, Code.line(i));
                        }
                    }
                }
            }
        }
        return otherwise;
    }

    /** Whether a method is only for the graphics card, so that nobody needs it in the browser. */
    static boolean only(ClassNode node, MethodNode method) {
        return method.desc.contains(CONTEXT) && !method.name.equals("<init>");
    }

    /** Changes with every change of a kernel's code. */
    public static String mark(Code code, Kernel kernel) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            for (var m : parts(code, kernel)) {
                var printer = new org.objectweb.asm.util.Textifier();
                m.accept(new org.objectweb.asm.util.TraceMethodVisitor(printer));
                var text = new java.io.StringWriter();
                printer.print(new java.io.PrintWriter(text, true));
                digest.update((m.name + m.desc + text.toString().replaceAll("LINENUMBER \\d+ L\\d+", "")).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return java.util.HexFormat.of().formatHex(digest.digest(), 0, 8);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static void write(Path to, String text) {
        try {
            Files.createDirectories(to.getParent());
            Files.writeString(to, text);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
