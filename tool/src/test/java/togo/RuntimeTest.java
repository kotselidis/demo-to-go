package togo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import togo.web.Json;

class RuntimeTest {

    private static final Path JAVA = Path.of("../runtime/src/main/java");

    /** Where the runtime has its own class for one of the JDK, its other classes have to take that one too. */
    @Test
    void theRuntimeUsesItsOwnClasses() throws Exception {
        var own = new ArrayList<String>();
        try (var all = Files.walk(JAVA.resolve("togo/java"))) {
            all.filter(f -> f.toString().endsWith(".java")).forEach(f -> own.add(JAVA.resolve("togo").relativize(f).toString().replace(".java", "").replace('\\', '/').replace('/', '.')));
        }
        var wrong = new ArrayList<String>();
        try (var all = Files.walk(JAVA)) {
            for (var file : all.filter(f -> f.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                for (String name : own) {
                    if (Pattern.compile("(?<![\\w.])" + Pattern.quote(name) + "(?![\\w])").matcher(text.replaceAll("(?s)/\\*.*?\\*/|//[^\n]*|\"[^\"\n]*\"", "")).find()) {
                        wrong.add(JAVA.relativize(file) + " names " + name);
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void readsAndWritesJson() {
        String text = "{\"a\":[1,2.5,null,true],\"b\":{\"c\":\"\\\"\\n\u00e9\"},\"d\":[]}";
        assertEquals(text, Json.write(Json.parse(text)));
        assertEquals("\"NaN\"", Json.write(Double.NaN));
        assertEquals("[[1,2],[]]", Json.write(new int[][] {{1, 2}, {}}));
        for (String wrong : List.of("", "{", "[1,", "{\"a\" 1}", "1 2", "tru", "\"a", "[1,]")) {
            assertThrows(IllegalArgumentException.class, () -> Json.parse(wrong), wrong);
        }
    }

    @Test
    void linksOfThePageBecomeRelative() {
        assertEquals("<script src=\"togo/page.js\"></script>\n<script src=\"app.js\">", Page.links("<script src=\"/app.js\">", Path.of("index.html")));
        assertEquals("url(../a.png) url(//other.org/b.png)", Page.links("url(/a.png) url(//other.org/b.png)", Path.of("css/site.css")));
        assertEquals("import x from './lib/x.js'", Page.links("import x from '/lib/x.js'", Path.of("app.js")));
    }
}
