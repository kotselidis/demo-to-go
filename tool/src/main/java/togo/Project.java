package togo;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Copies a demo into a Maven project that builds its web site. The original stays as it is. */
public final class Project {

    /** Only for computers with TornadoVM. The WGSL is in the project already. */
    private static final Set<String> NATIVE = Set.of("tornado-runtime", "tornado-assembly", "jam-native");
    private static final String CHANGES = "changes.patch";
    private static final Set<String> SKIP = Set.of("target", ".git", ".idea", ".vscode", "node_modules", ".DS_Store");

    private Project() {
    }

    public static void delete(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes a) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void copy(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) throws IOException {
                if (!dir.equals(from) && SKIP.contains(dir.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes a) throws IOException {
                if (!SKIP.contains(file.getFileName().toString())) {
                    Files.copy(file, to.resolve(from.relativize(file).toString()), StandardCopyOption.REPLACE_EXISTING);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Every change has to fit exactly, because half of them would make another demo. */
    private static void change(Path changes, Path to) throws IOException {
        try {
            var process = new ProcessBuilder("patch", "-p1", "--batch", "--forward", "--fuzz=0", "-E", "-i", changes.toAbsolutePath().toString()).directory(to.toFile()).redirectErrorStream(true).start();
            process.getOutputStream().close();
            String said = new String(process.getInputStream().readAllBytes());
            if (process.waitFor() != 0) {
                throw new Problem.Stop("The recipe is for another version of the demo. These changes do not fit:\n" + said);
            }
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    /** @param recipe a folder with a togo.txt, a src folder that goes over the demo's, and a changes.patch, or null. It needs none of them */
    public static void create(Path demo, Path to, Path recipe, Settings more) throws IOException {
        var pom = demo.resolve("pom.xml");
        if (!Files.exists(pom)) {
            throw new Problem.Stop("There is no pom.xml in " + demo + ". The tool takes demos that Maven builds");
        }
        if (!Files.isDirectory(demo.resolve("src/main/java"))) {
            throw new Problem.Stop("There is no src/main/java in " + demo + ". If the demo has several modules, name the one with the page");
        }
        Files.createDirectories(to);
        copy(demo.resolve("src/main"), to.resolve("src/main"));
        var settings = Settings.none();
        if (recipe != null) {
            settings = Settings.read(recipe.resolve(Settings.FILE));
            if (Files.isDirectory(recipe.resolve("src"))) {
                copy(recipe.resolve("src"), to.resolve("src"));
            }
            if (Files.exists(recipe.resolve(CHANGES))) {
                change(recipe.resolve(CHANGES), to);
            }
        }
        settings.with(more).write(to.resolve(Settings.FILE));
        for (String name : List.of("mvnw", "mvnw.cmd", ".mvn")) {
            var from = demo.resolve(name);
            if (Files.isDirectory(from)) {
                copy(from, to.resolve(name));
            } else if (Files.exists(from)) {
                Files.copy(from, to.resolve(name), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
            }
        }
        Files.writeString(to.resolve(".gitignore"), "target/\nfiles/\n");
        var lib = to.resolve("lib");
        Files.createDirectories(lib);
        for (String name : List.of("togo.web.Js", "togo.Main")) {
            Files.copy(jar(name), lib.resolve(name.equals("togo.Main") ? "togo-tool.jar" : "togo-runtime.jar"), StandardCopyOption.REPLACE_EXISTING);
        }
        page(lib.resolve("togo-runtime.jar"), lib.resolve("togo-page.jar"));
        write(change(pom), to.resolve("pom.xml"));
    }

    /** What Java that is written for the page may use by name. The whole runtime would hide Quarkus and TornadoVM from the compiler. */
    private static void page(Path runtime, Path to) throws IOException {
        try (var in = new java.util.zip.ZipFile(runtime.toFile()); var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(to))) {
            for (var e : java.util.Collections.list(in.entries())) {
                if (!e.isDirectory() && e.getName().startsWith("togo/web/")) {
                    out.putNextEntry(new java.util.zip.ZipEntry(e.getName()));
                    in.getInputStream(e).transferTo(out);
                }
            }
        }
    }

    private static Element element(Document doc, String name, String text) {
        var e = doc.createElement(name);
        e.setTextContent(text);
        return e;
    }

    private static Path jar(String name) {
        try {
            var place = Path.of(Class.forName(name).getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isDirectory(place)) { // while testing
                var jar = Files.createTempFile("togo", ".jar");
                try (var out = new java.util.jar.JarOutputStream(Files.newOutputStream(jar)); var all = Files.walk(place)) {
                    for (var file : all.filter(Files::isRegularFile).toList()) {
                        out.putNextEntry(new java.util.jar.JarEntry(place.relativize(file).toString().replace(File.separatorChar, '/')));
                        Files.copy(file, out);
                    }
                }
                return jar;
            }
            return place;
        } catch (ReflectiveOperationException | java.net.URISyntaxException | IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // pom.xml

    private static Element child(Node of, String name) {
        for (var c = of.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && e.getTagName().equals(name)) {
                return e;
            }
        }
        return null;
    }

    private static String text(Node of, String name) {
        var e = child(of, name);
        return e == null ? "" : e.getTextContent().strip();
    }

    private static List<Element> children(Node of, String name) {
        var all = new ArrayList<Element>();
        for (var c = of == null ? null : of.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e && e.getTagName().equals(name)) {
                all.add(e);
            }
        }
        return all;
    }

    private static void remove(Node e) {
        var before = e.getPreviousSibling();
        if (before != null && before.getNodeType() == Node.TEXT_NODE && before.getTextContent().isBlank()) {
            before.getParentNode().removeChild(before);
        }
        e.getParentNode().removeChild(e);
    }

    /** The demo's own pom.xml, without Quarkus' build and without TornadoVM's drivers, and with ours. */
    static Document change(Path pom) throws IOException {
        Document doc;
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            doc = factory.newDocumentBuilder().parse(pom.toFile());
        } catch (javax.xml.parsers.ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new Problem.Stop("Cannot read " + pom + ": " + e.getMessage());
        }
        var project = doc.getDocumentElement();
        for (var d : children(child(project, "dependencies"), "dependency")) {
            String name = text(d, "artifactId");
            if (text(d, "scope").equals("test") || name.startsWith("tornado-drivers") || NATIVE.contains(name)) {
                remove(d);
            }
        }
        var dependencies = child(project, "dependencies");
        if (dependencies == null) {
            dependencies = doc.createElement("dependencies");
            project.appendChild(dependencies);
        }
        var page = doc.createElement("dependency");
        String[][] says = {{"groupId", "togo"}, {"artifactId", "togo-page"}, {"version", "1"}, {"scope", "system"}, {"systemPath", "${project.basedir}/lib/togo-page.jar"}};
        for (String[] what : says) {
            page.appendChild(doc.createTextNode("\n            "));
            page.appendChild(element(doc, what[0], what[1]));
        }
        page.appendChild(doc.createTextNode("\n        "));
        dependencies.appendChild(doc.createTextNode("    "));
        dependencies.appendChild(page);
        dependencies.appendChild(doc.createTextNode("\n    "));
        for (String name : List.of("profiles", "distributionManagement", "reporting")) {
            var e = child(project, name);
            if (e != null) {
                remove(e);
            }
        }
        var build = child(project, "build");
        if (build == null) {
            build = doc.createElement("build");
            project.appendChild(build);
        }
        var plugins = child(build, "plugins");
        if (plugins == null) {
            plugins = doc.createElement("plugins");
            build.appendChild(plugins);
        }
        for (var p : children(plugins, "plugin")) {
            if (!Set.of("maven-compiler-plugin", "maven-resources-plugin").contains(text(p, "artifactId"))) {
                remove(p);
            }
        }
        var ours = Project.class.getResourceAsStream("/togo/plugin.xml");
        try (ours) {
            var plugin = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ours).getDocumentElement();
            for (var p : children(plugin, "plugin")) {
                plugins.appendChild(doc.importNode(p, true));
            }
        } catch (javax.xml.parsers.ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new IllegalStateException(e);
        }
        return doc;
    }

    private static void write(Document doc, Path to) throws IOException {
        try {
            var t = TransformerFactory.newInstance().newTransformer();
            doc.setXmlStandalone(true);
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            Files.writeString(to, "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            try (var out = Files.newOutputStream(to, java.nio.file.StandardOpenOption.APPEND)) {
                t.transform(new DOMSource(doc), new StreamResult(out));
                out.write('\n');
            }
        } catch (javax.xml.transform.TransformerException e) {
            throw new IOException(e);
        }
    }

    /** Lets Maven compile the project's Java, without its page. @return target/classes */
    public static Path compile(Path project) throws IOException {
        var command = new ArrayList<String>();
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        var own = project.resolve(windows ? "mvnw.cmd" : "mvnw");
        command.add(Files.exists(own) ? own.toAbsolutePath().toString() : windows ? "mvn.cmd" : "mvn");
        command.addAll(List.of("-q", "-B", "compile"));
        var process = new ProcessBuilder(command).directory(project.toFile()).redirectErrorStream(true).start();
        process.getOutputStream().close();
        String said = new String(process.getInputStream().readAllBytes());
        try {
            if (process.waitFor() != 0) {
                throw new Problem.Stop("The demo does not compile:\n" + said);
            }
        } catch (InterruptedException e) {
            throw new UncheckedIOException(new IOException(e));
        }
        return project.resolve("target/classes");
    }
}
