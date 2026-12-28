package togo;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.tools.ToolProvider;
import org.objectweb.asm.tree.MethodNode;
import org.teavm.backend.javascript.JSModuleType;
import org.teavm.dependency.DependencyInfo;
import org.teavm.diagnostics.DefaultProblemTextConsumer;
import org.teavm.model.MethodReference;
import org.teavm.tooling.EmptyTeaVMToolLog;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.TeaVMTool;
import org.teavm.tooling.TeaVMToolException;
import org.teavm.vm.TeaVMOptimizationLevel;

/** Makes the web site from the compiled classes of a demo. */
public final class Build {

    /** @param problems that somebody has to solve come first @param leftOut names from the settings that really were needed */
    public record Result(List<Kernels.Made> kernels, List<Problem> problems, List<String> sockets, List<String> answers, Set<String> leftOut, long size) {

        public boolean works() {
            return problems.stream().noneMatch(p -> p.kind() == Problem.Kind.CHANGE);
        }
    }

    private final Code code;
    private final Settings settings;
    private final Path kernels, work, site;

    /**
     * @param classes with the resources beside them, as Maven puts them into target/classes
     * @param kernels where the WGSL is, and where new WGSL goes
     * @param site the folder for the web site; it is not touched if something does not work
     */
    public Build(Path classes, Settings settings, Path kernels, Path work, Path site) {
        this.code = Code.read(classes);
        this.settings = settings;
        this.kernels = kernels;
        this.work = work;
        this.site = site;
    }

    public Result run() throws IOException {
        if (code.classes.isEmpty()) {
            throw new Problem.Stop("There are no classes in " + code.folder);
        }
        if (!Files.isDirectory(code.folder.resolve(Page.FOLDER))) {
            throw new Problem.Stop("This demo has no web page in src/main/resources/" + Page.FOLDER);
        }
        var problems = new TreeSet<Problem>();
        var made = kernels();
        var support = new Support(code);
        var gaps = new Gaps(code, support);
        var wiring = new Wiring(code, support);
        String start = wiring.write(main());
        var classes = work.resolve("classes");
        TeaVMTool tool = null;
        var foreign = new LinkedHashSet<Problem>();
        for (int round = 0; round < 12; round++) { // what TeaVM cannot compile is taken out, until the rest works
            Project.delete(classes);
            new Rewrite(code, support, gaps.gaps).to(classes);
            compile(start, classes);
            tool = teavm(classes);
            var again = problems(tool, support, gaps, foreign);
            if (!again) {
                break;
            }
        }
        Set<String> used = new TreeSet<>();
        var reached = reached(tool, support);
        for (var gap : gaps.gaps.values()) {
            if (reached.contains(gap.method())) {
                String out = settings.covers(gap.where());
                if (out == null) {
                    problems.add(new Problem(Problem.Kind.CHANGE, gap.where(), gap.place(), capital(gap.why())));
                } else {
                    used.add(out);
                }
            }
        }
        var called = calledKernels(reached);
        for (var m : made) {
            if (called.contains(m.kernel().name())) {
                for (var p : m.problems()) {
                    String out = settings.covers(p.where());
                    if (out == null || p.kind() == Problem.Kind.NOTE) {
                        problems.add(p);
                    } else {
                        used.add(out);
                    }
                }
            }
        }
        for (var p : wiring.problems) {
            String out = settings.covers(p.where());
            if (out == null) {
                problems.add(p);
            } else {
                used.add(out);
            }
        }
        problems.addAll(foreign);
        var reachedNames = new HashSet<String>();
        for (var node : code.classes.values()) {
            node.methods.stream().filter(reached::contains).forEach(m -> reachedNames.add(Code.where(node, m.name)));
        }
        gaps.notes.stream().filter(n -> reachedNames.contains(n.where()) && settings.covers(n.where()) == null).forEach(problems::add);
        for (String out : settings.leftOut().keySet()) {
            if (!exists(out)) {
                problems.add(new Problem(Problem.Kind.CHANGE, out, Settings.FILE, "The demo has no such class or method, so nobody can leave it out"));
            }
        }
        var page = new Page(code.folder, wiring.answers, settings.forVisitors());
        problems.addAll(page.look());
        var result = new Result(made, List.copyOf(problems), List.copyOf(wiring.sockets), wiring.answers.stream().map(a -> a.method() + " " + a.text()).toList(), used, 0);
        if (!result.works()) {
            return result;
        }
        var fresh = work.resolve("site");
        Project.delete(fresh);
        page.write(fresh, made.stream().filter(m -> called.contains(m.kernel().name())).toList(), work.resolve("js").resolve("demo.js"));
        Project.delete(site);
        Files.createDirectories(site.toAbsolutePath().getParent());
        Files.move(fresh, site);
        long size;
        try (var all = Files.walk(site)) {
            size = all.filter(Files::isRegularFile).mapToLong(f -> f.toFile().length()).sum();
        }
        return new Result(made, result.problems, result.sockets, result.answers, used, size);
    }

    private static String capital(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private boolean exists(String name) {
        for (var node : code.classes.values()) {
            if (code.source(node.name).equals(name) || node.methods.stream().anyMatch(m -> Code.where(node, m.name).equals(name))) {
                return true;
            }
        }
        return false;
    }

    private String main() {
        if (settings.main() != null) {
            String name = settings.main();
            return code.classes.keySet().stream().filter(c -> code.source(c).equals(name)).findFirst().orElseThrow(() -> new Problem.Stop("There is no class " + name));
        }
        var all = code.classes.values().stream().filter(c -> Code.annotation(c.visibleAnnotations, "io/quarkus/runtime/annotations/QuarkusMain") != null).toList();
        if (all.size() > 1) {
            throw new Problem.Stop("More than one class has @QuarkusMain. " + Settings.FILE + " can say which one, with a line such as main: " + Code.dots(all.getFirst().name));
        }
        return all.isEmpty() ? null : all.getFirst().name;
    }

    // Kernels

    /** Takes the WGSL that is there, and lets TornadoVM write what is missing or whose Java has changed. */
    private List<Kernels.Made> kernels() throws IOException {
        var all = Kernels.find(code);
        var made = new TreeMap<String, Kernels.Made>();
        var missing = new ArrayList<Kernels.Kernel>();
        for (var k : all) {
            var file = kernels.resolve(k.name() + ".wgsl");
            String first = "// " + Kernels.mark(code, k) + "\n", text = Files.exists(file) ? Files.readString(file) : "";
            if (text.startsWith(first)) {
                var node = code.classes.get(k.owner());
                made.put(k.name(), new Kernels.Made(k, text, Kernels.look(code, k, text, Code.dots(k.owner()) + "." + k.method(), Code.place(node, Code.line(Kernels.parts(code, k).iterator().next())))));
            } else {
                missing.add(k);
            }
        }
        if (!missing.isEmpty()) {
            String home = System.getenv("TORNADOVM_HOME");
            if (home == null) {
                throw new Problem.Stop("There is no WGSL yet for " + String.join(", ", missing.stream().map(Kernels.Kernel::name).toList()) + ", or its Java has changed. Set TORNADOVM_HOME to a TornadoVM that was built with BACKEND=webgpu");
            }
            for (var m : Kernels.emit(code, missing, Path.of(home))) {
                if (m.wgsl() != null) {
                    String text = "// " + Kernels.mark(code, m.kernel()) + "\n" + m.wgsl();
                    Kernels.write(kernels.resolve(m.kernel().name() + ".wgsl"), text);
                    m = new Kernels.Made(m.kernel(), text, m.problems());
                }
                made.put(m.kernel().name(), m);
            }
        }
        return List.copyOf(made.values());
    }

    private Set<String> calledKernels(Set<MethodNode> reached) {
        var all = new HashSet<String>();
        for (var m : reached) {
            for (var i : m.instructions) {
                if (i instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode d && Kernels.handle(d) != null) {
                    all.add(Kernels.name(code, Kernels.handle(d)));
                }
            }
        }
        return all;
    }

    // Java

    static List<File> libraries() {
        var all = new LinkedHashSet<File>();
        for (String name : List.of("togo.web.Js", "org.teavm.jso.JSBody", "org.teavm.jso.typedarrays.Int8Array", "org.teavm.interop.Async")) {
            try {
                all.add(new File(Class.forName(name, false, Build.class.getClassLoader()).getProtectionDomain().getCodeSource().getLocation().toURI()));
            } catch (ReflectiveOperationException | java.net.URISyntaxException e) {
                throw new IllegalStateException(e);
            }
        }
        return List.copyOf(all);
    }

    private void compile(String start, Path classes) throws IOException {
        var source = work.resolve("source/togo/app/Start.java");
        Kernels.write(source, start);
        var path = new StringBuilder(classes.toString());
        libraries().forEach(l -> path.append(File.pathSeparator).append(l));
        var said = new java.io.ByteArrayOutputStream();
        int status = ToolProvider.getSystemJavaCompiler().run(null, said, said, "-nowarn", "-proc:none", "-cp", path.toString(), "-d", classes.toString(), source.toString());
        if (status != 0) {
            throw new Problem.Stop("The Java between the page and the demo does not compile. This is a mistake of demo-to-go, or something in the demo that it does not know:\n" + said);
        }
    }

    private TeaVMTool teavm(Path classes) {
        var tool = new TeaVMTool();
        tool.setMainClass("togo.app.Start");
        tool.setTargetDirectory(work.resolve("js").toFile());
        tool.setTargetFileName("demo.js");
        tool.setTargetType(TeaVMTargetType.JAVASCRIPT);
        tool.setJsModuleType(JSModuleType.ES2015);
        tool.setOptimizationLevel(TeaVMOptimizationLevel.ADVANCED);
        tool.setObfuscated(!Boolean.getBoolean("togo.readable"));
        tool.setAsyncEnabled(true);
        tool.setStrict(true); // wrong indexes and casts fail as on the JVM
        tool.getTransformers().add(Mend.class.getName());
        tool.setLog(new EmptyTeaVMToolLog());
        try {
            tool.setClassLoader(new URLClassLoader(new URL[] {classes.toUri().toURL()}, Build.class.getClassLoader()));
            tool.generate();
        } catch (TeaVMToolException | java.net.MalformedURLException e) {
            throw new IllegalStateException("TeaVM failed", e);
        }
        return tool;
    }

    private Map<String, MethodNode> byName(Support support) {
        var map = support.remapper();
        var all = new HashMap<String, MethodNode>();
        for (var node : code.classes.values()) {
            node.methods.forEach(m -> all.put(Code.dots(node.name) + "." + m.name + map.mapMethodDesc(m.desc), m));
        }
        return all;
    }

    private Set<MethodNode> reached(TeaVMTool tool, Support support) {
        var names = byName(support);
        var all = java.util.Collections.<MethodNode>newSetFromMap(new java.util.IdentityHashMap<>());
        for (var m : tool.getDependencyInfo().getReachableMethods()) {
            var mine = names.get(m.getClassName() + "." + m.getDescriptor());
            if (mine != null) {
                all.add(mine);
            }
        }
        return all;
    }

    /** Puts what TeaVM complains about to the methods of the demo where it comes from. @return whether there was something new */
    private boolean problems(TeaVMTool tool, Support support, Gaps gaps, Set<Problem> foreign) {
        var names = byName(support);
        var owners = new java.util.IdentityHashMap<MethodNode, org.objectweb.asm.tree.ClassNode>();
        code.classes.values().forEach(n -> n.methods.forEach(m -> owners.put(m, n)));
        var info = tool.getDependencyInfo();
        var found = new java.util.IdentityHashMap<MethodNode, Set<String>>();
        boolean fresh = false;
        for (var p : tool.getProblemProvider().getSevereProblems()) {
            var text = new DefaultProblemTextConsumer();
            p.render(text);
            String what = text.getText().replaceAll("^(Class|Method|Field) (\\S+) was not found.*", "$2").replaceAll("^(\\S+?)\\((.*)\\).*", "$1");
            var where = p.getLocation() == null ? null : p.getLocation().getMethod();
            var mine = where == null ? Set.<MethodNode>of() : callers(info, where, names);
            if (mine.isEmpty()) {
                fresh |= foreign.add(new Problem(Problem.Kind.CHANGE, where == null ? "TeaVM" : where.getClassName() + "." + where.getName(), "", "TeaVM says: " + text.getText()));
            }
            for (var m : mine) {
                found.computeIfAbsent(m, n -> new LinkedHashSet<>()).add(what);
            }
        }
        for (var e : found.entrySet()) {
            var node = owners.get(e.getKey());
            fresh |= gaps.gaps.putIfAbsent(e.getKey(), new Gaps.Gap(node, e.getKey(), List.copyOf(e.getValue()), Code.place(node, Code.line(e.getKey())))) == null;
        }
        return fresh;
    }

    /** The methods of the demo that lead to a method, perhaps through some of the JDK. */
    private static Set<MethodNode> callers(DependencyInfo info, MethodReference of, Map<String, MethodNode> mine) {
        var seen = new HashSet<MethodReference>();
        var next = new ArrayDeque<MethodReference>();
        var found = java.util.Collections.<MethodNode>newSetFromMap(new java.util.IdentityHashMap<>());
        next.add(of);
        while (!next.isEmpty()) {
            var at = next.poll();
            if (!seen.add(at)) {
                continue;
            }
            var method = mine.get(at.getClassName() + "." + at.getDescriptor());
            if (method != null) {
                found.add(method);
                continue;
            }
            var node = info.getCallGraph().getNode(at);
            if (node != null) {
                node.getCallerCallSites().forEach(s -> s.getCallers().forEach(c -> next.add(c.getMethod())));
            }
        }
        return found;
    }
}
