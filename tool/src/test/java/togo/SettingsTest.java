package togo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsTest {

    @TempDir
    Path folder;

    private Settings read(String text) throws Exception {
        return Settings.read(Files.writeString(folder.resolve("togo.txt"), text));
    }

    @Test
    void readsWhatItWrites() throws Exception {
        var s = read("# a remark\n\nmain: demo.Main\nleave out demo.Voice: The narrator is silent: sorry.\nnote: Slower.\nfile data/a.bin: https://example.org/a.bin\n");
        assertEquals("demo.Main", s.main());
        assertEquals(Map.of("demo.Voice", "The narrator is silent: sorry."), s.leftOut());
        assertEquals(List.of("Slower."), s.notes());
        assertEquals(Map.of("data/a.bin", "https://example.org/a.bin"), s.files());
        s.write(folder.resolve("again.txt"));
        assertEquals(s, Settings.read(folder.resolve("again.txt")));
    }

    /** Whatever is left out, the visitor reads about it. */
    @Test
    void theVisitorReadsWhatIsLeftOut() throws Exception {
        var s = read("leave out demo.Voice: The narrator is silent.\nnote: Slower.\n");
        assertTrue(s.forVisitors().containsAll(List.of("The narrator is silent.", "Slower.")));
        assertThrows(Problem.Stop.class, () -> read("leave out demo.Voice\n"));
        assertThrows(Problem.Stop.class, () -> read("leave out demo.Voice:  \n"));
    }

    @Test
    void refusesWhatItDoesNotKnow() {
        assertThrows(Problem.Stop.class, () -> read("leaveout demo.Voice: Silent.\n"));
    }

    /** Inside of Maven, getResources does not find the classes of the JDK. The build needs some of them. */
    @Test
    void findsClassesOfTheJdkAlsoInsideMaven() throws Exception {
        var urls = new java.util.ArrayList<java.net.URL>();
        for (String place : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            urls.add(java.nio.file.Path.of(place).toUri().toURL());
        }
        try (var maven = new java.net.URLClassLoader(urls.toArray(java.net.URL[]::new), ClassLoader.getPlatformClassLoader()) {
            @Override
            public java.util.Enumeration<java.net.URL> getResources(String name) throws java.io.IOException {
                return findResources(name);
            }
        }) {
            var field = maven.loadClass("togo.Support").getDeclaredField("LOADER");
            field.setAccessible(true);
            var loader = (ClassLoader) field.get(null);
            assertFalse(maven.getResources("java/util/concurrent/ThreadFactory.class").hasMoreElements());
            assertTrue(loader.getResources("togo/Support.class").hasMoreElements());
            assertEquals(1, java.util.Collections.list(loader.getResources("java/util/concurrent/ThreadFactory.class")).size());
        }
    }
}
