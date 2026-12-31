package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Applies the architecture rules to the project, and to examples that break them. */
public class ArchitectureTest {
    private static final String CORE = "core/src/main/java/xoom/frame/core/";
    private static final String APP = "app/src/main/java/xoom/frame/";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void projectFollowsTheRules() throws IOException {
        ArchitectureRules rules = new ArchitectureRules(folderFrom("xoom.core.main"), folderFrom("xoom.core.test"),
                folderFrom("xoom.app.main"), folderFrom("xoom.app.test"));

        // Without these, reading the wrong folders would look like a project without violations.
        List<String> read = rules.filesRead();
        assertTrue("No code of app in " + read, read.toString().contains("app/src/main/java/"));
        assertTrue("No tests of app in " + read, read.toString().contains("app/src/test/java/"));
        assertTrue("This test is not in " + read,
                read.contains("core/src/test/java/xoom/frame/core/ArchitectureTest.java"));
        assertEquals(Collections.emptyList(), rules.violations());
    }

    @Test
    public void rejectsAndroidInCore() throws IOException {
        String file = CORE + "Clock.java";
        assertRejects(project().with(file, "import android.util.Log;"), file, "android.util.Log");
        assertRejects(project().with(file, "import android.util.*;"), file, "android.util.*");
        assertRejects(project().with(file, "import static android.util.Log.d;"), file, "android.util.Log.d");
        assertRejects(project().with(file, "class Clock { android.os.Bundle b; }"), file, "android.os.Bundle");
        assertRejects(project().with(file, "class Clock { int i = android.R.id.text1; }"), file, "android.R");
        assertRejects(project().with(file, "class Clock { android . os\n. /* x */ Bundle b; }"),
                file, "android.os.Bundle");
    }

    @Test
    public void rejectsForeignImportsInCore() throws IOException {
        String file = CORE + "Clock.java";
        assertRejects(project().with(file, "import com.google.gson.Gson;"), file, "com.google.gson.Gson");
        assertRejects(project().with(file, "class Clock { com.google.gson.Gson g; }"), file, "com.google.gson.Gson");
        // It comes with Android, not with Java.
        assertRejects(project().with(file, "import org.json.JSONObject;"), file, "org.json.JSONObject");
        assertRejects(project().with(file, "import xoom.frame.ui.Screen;"), file, "xoom.frame.ui.Screen");
        assertAccepts(project().with(file, "import java.util.List;\nimport javax.crypto.Cipher;\n"
                + "import xoom.frame.core.Level;\nclass Clock { java.io.File f; }"));
    }

    @Test
    public void rejectsForeignImportsInApp() throws IOException {
        String file = APP + "ui/Screen.java";
        assertRejects(project().with(file, "import com.google.gson.Gson;"), file, "com.google.gson.Gson");
        assertRejects(project().with(file, "import com.google.gson.*;"), file, "com.google.gson.*");
        assertRejects(project().with(file, "import static org.junit.Assert.fail;"), file, "org.junit.Assert.fail");
        assertRejects(project().with(file, "class Screen { com.google.gson.Gson g; }"), file, "com.google.gson.Gson");
        // Not android.*, although it starts alike.
        assertRejects(project().with(file, "import androidx.core.view.ViewCompat;"),
                file, "androidx.core.view.ViewCompat");
        assertAccepts(project().with(file, "import android.app.Activity;\nimport java.util.List;\n"
                + "import javax.crypto.Cipher;\nimport org.json.JSONObject;\nimport xoom.frame.R;\n"
                + "import xoom.frame.core.Clock;\nimport xoom.frame.ui.Theme;\n"
                + "class Screen { int w = params.WRAP_CONTENT + this.params.WRAP_CONTENT; }"));
    }

    @Test
    public void rejectsJavaMissingInAndroid4() throws IOException {
        for (String file : Arrays.asList(CORE + "Clock.java", APP + "ui/Screen.java")) {
            assertRejects(project().with(file, "import java.time.LocalTime;"), file, "java.time.LocalTime");
            assertRejects(project().with(file, "import java.time.*;"), file, "java.time.*");
            assertRejects(project().with(file, "import static java.time.DayOfWeek.MONDAY;"),
                    file, "java.time.DayOfWeek.MONDAY");
            assertRejects(project().with(file, "import java.util.stream.Collectors;"),
                    file, "java.util.stream.Collectors");
            assertRejects(project().with(file, "class A { Object o = java.util.stream.Stream.of(1); }"),
                    file, "java.util.stream.Stream");
        }
    }

    @Test
    public void rejectsImportsBetweenAppFolders() throws IOException {
        List<String> folders = Arrays.asList("photos", "power", "charger", "ui");
        for (String from : folders) {
            for (String to : folders) {
                String file = APP + from + "/A.java";
                String used = "xoom.frame." + to + ".B";
                if (from.equals(to)) {
                    assertAccepts(project().with(file, "import " + used + ";"));
                } else {
                    assertRejects(project().with(file, "import " + used + ";"), file, used);
                }
            }
        }
        String file = APP + "ui/A.java";
        assertRejects(project().with(file, "import xoom.frame.photos.*;"), file, "xoom.frame.photos.*");
        assertRejects(project().with(file, "import static xoom.frame.photos.B.load;"),
                file, "xoom.frame.photos.B.load");
        assertRejects(project().with(file, "class A { xoom.frame.photos.B b; }"), file, "xoom.frame.photos.B");
        String nested = APP + "ui/settings/A.java";
        assertRejects(project().with(nested, "import xoom.frame.power.B;"), nested, "xoom.frame.power.B");
    }

    @Test
    public void letsTheRootImportEveryFolder() throws IOException {
        assertAccepts(project()
                .with(APP + "Start.java", "import xoom.frame.photos.A;\nimport xoom.frame.power.B;\n"
                        + "import xoom.frame.charger.C;\nimport xoom.frame.ui.D;\nclass Start {}")
                .with(APP + "photos/A.java", "public class A {}")
                .with(APP + "power/B.java", "public class B {}")
                .with(APP + "charger/C.java", "public class C {}")
                .with(APP + "ui/D.java", "public class D {}"));
    }

    @Test
    public void rejectsUnknownAppFolders() throws IOException {
        for (String file : Arrays.asList(APP + "utils/A.java", APP + "core/A.java", "app/src/main/java/other/A.java")) {
            assertRejects(project().with(file, "class A {}"), file);
        }
        assertAccepts(project().with(APP + "ui/settings/A.java", "class A {}"));
    }

    // Without this, a file could be in one folder and use another as its own package, without imports.
    @Test
    public void rejectsAPackageThatIsNotTheFolder() throws IOException {
        String file = APP + "ui/A.java";
        assertRejects(project().withText(file, "package xoom.frame.photos;\nclass A {}"), file, "xoom.frame.photos");
    }

    @Test
    public void rejectsImportCycles() throws IOException {
        String a = CORE + "a/A.java";
        String b = CORE + "b/B.java";
        String c = CORE + "c/C.java";
        String importsA = "import xoom.frame.core.a.A;";
        String importsB = "import xoom.frame.core.b.B;";
        String importsC = "import xoom.frame.core.c.C;";
        assertRejects(project().with(a, importsB).with(b, importsA), a, b);
        assertRejects(project().with(a, importsB).with(b, importsC).with(c, importsA), a, b, c);
        assertRejects(project().with(a, importsB).with(b, "import static xoom.frame.core.a.A.now;"), a, b);
        assertRejects(project().with(a, importsB).with(b, "class B { xoom.frame.core.a.A a; }"), a, b);
        assertRejects(project().with(a, importsB).with(b, "import xoom.frame.core.a.*;\nclass B { A a; }"), a, b);
        String start = APP + "Start.java";
        String screen = APP + "ui/Screen.java";
        assertRejects(project().with(start, "import xoom.frame.ui.Screen;").with(screen, "import xoom.frame.Start;"),
                start, screen);
        // Two ways to the same file, and a file that imports its own nested class.
        assertAccepts(project().with(a, importsB + importsC).with(b, importsC)
                .with(c, "import xoom.frame.core.c.C.Mode;"));
    }

    @Test
    public void accepts300Lines() throws IOException {
        for (String file : filesOfEverySourceSet()) {
            assertAccepts(project().withText(file, textOf(file, 300)));
            assertAccepts(project().withText(file, textOf(file, 300) + "\n"));
        }
    }

    @Test
    public void rejects301Lines() throws IOException {
        for (String file : filesOfEverySourceSet()) {
            assertRejects(project().withText(file, textOf(file, 301)), file, "301");
        }
    }

    @Test
    public void ignoresCommentsAndQuotedText() throws IOException {
        assertAccepts(project().with(CORE + "Clock.java", "// import android.util.Log;\n"
                + "/* import java.time.LocalTime;\n * android.os.Bundle */\n"
                + "class Clock { String s = \"\\\" android.os.Bundle\"; char c = '\"'; } // \" java.time.LocalTime"));
        // The marks of a comment inside a text don't hide the code after it.
        assertRejects(project().with(CORE + "Clock.java", "class Clock { String s = \"/*\"; android.os.Bundle b; }"),
                CORE + "Clock.java", "android.os.Bundle");
    }

    private static List<String> filesOfEverySourceSet() {
        return Arrays.asList(CORE + "A.java", "core/src/test/java/xoom/frame/core/ATest.java",
                APP + "ui/A.java", "app/src/test/java/xoom/frame/ui/ATest.java");
    }

    private static String textOf(String file, int lines) {
        StringBuilder text = new StringBuilder("package " + packageOf(file) + ";");
        for (int i = 1; i < lines; i++) {
            text.append("\n// line");
        }
        return text.toString();
    }

    private static String packageOf(String file) {
        return file.substring(file.indexOf("/java/") + "/java/".length(), file.lastIndexOf('/')).replace('/', '.');
    }

    private static void assertAccepts(Example example) throws IOException {
        assertEquals(Collections.emptyList(), example.violations());
    }

    /** The example breaks exactly one rule, and its message has every part. */
    private static void assertRejects(Example example, String... parts) throws IOException {
        List<String> violations = example.violations();
        assertEquals(violations.toString(), 1, violations.size());
        for (String part : parts) {
            assertTrue(violations + " doesn't name " + part, violations.get(0).contains(part));
        }
    }

    private static File folderFrom(String property) {
        String path = System.getProperty(property);
        assertNotNull("The build did not pass " + property, path);
        return new File(path);
    }

    private Example project() throws IOException {
        return new Example(folder.newFolder());
    }

    /** A temporary project. The source folders where it has no files don't exist. */
    private static class Example {
        private final File root;

        Example(File root) {
            this.root = root;
        }

        /** Adds the package of its folder to the code. */
        Example with(String file, String code) throws IOException {
            return withText(file, "package " + packageOf(file) + ";\n" + code);
        }

        Example withText(String file, String text) throws IOException {
            File target = new File(root, file);
            Files.createDirectories(target.getParentFile().toPath());
            Files.write(target.toPath(), text.getBytes(StandardCharsets.UTF_8));
            return this;
        }

        List<String> violations() throws IOException {
            return new ArchitectureRules(new File(root, "core/src/main"), new File(root, "core/src/test"),
                    new File(root, "app/src/main"), new File(root, "app/src/test")).violations();
        }
    }
}
