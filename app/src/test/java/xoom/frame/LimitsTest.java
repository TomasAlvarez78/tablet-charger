package xoom.frame;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Compares the dependencies and permissions of the project with the accepted ones, written here. Accepting a new one is the
 * user's decision.
 */
public class LimitsTest {
    private static final String JUNIT = "junit:junit:4.13.2";
    // JUnit brings it.
    private static final String HAMCREST = "org.hamcrest:hamcrest-core:1.3";

    /** As the build lists them: module, main or test, and dependency. The app itself has none. */
    private static final List<String> ACCEPTED_DEPENDENCIES = Arrays.asList(
            "core test " + JUNIT, "core test " + HAMCREST, "app test " + JUNIT, "app test " + HAMCREST);

    private static final List<String> ACCEPTED_PERMISSIONS =
            Arrays.asList("android.permission.WAKE_LOCK", "android.permission.RECEIVE_BOOT_COMPLETED");

    @Test
    public void hasOnlyAcceptedDependencies() throws IOException {
        List<String> dependencies = new ArrayList<>();
        dependencies.addAll(linesFrom("xoom.core.dependencies"));
        dependencies.addAll(linesFrom("xoom.app.dependencies"));

        // Without this, reading an empty list would look like a project without new dependencies.
        for (String accepted : ACCEPTED_DEPENDENCIES) {
            assertTrue(accepted + " is not in " + dependencies, dependencies.contains(accepted));
        }
        assertEquals(Collections.emptyList(), dependencyViolations(dependencies));
    }

    @Test
    public void rejectsANewDependency() {
        String gson = "com.google.code.gson:gson:2.10.1";
        for (String module : Arrays.asList("core", "app")) {
            assertRejectsDependency(module, "main", gson);
            assertRejectsDependency(module, "test", gson);
            // Accepted in the tests, not in the app.
            assertRejectsDependency(module, "main", JUNIT);
            assertRejectsDependency(module, "main", HAMCREST);
            assertRejectsDependency(module, "test", "junit:junit:4.12");
            assertRejectsDependency(module, "main", module + "/libs/loose file.jar");
        }
    }

    @Test
    public void asksOnlyForAcceptedPermissions() throws Exception {
        List<String> permissions = permissionsIn(new InputSource(new File(pathFrom("xoom.manifest")).toURI().toString()));

        for (String accepted : ACCEPTED_PERMISSIONS) {
            assertTrue(accepted + " is not in " + permissions, permissions.contains(accepted));
        }
        assertEquals(Collections.emptyList(), permissionViolations(permissions));
    }

    @Test
    public void rejectsANewPermission() throws Exception {
        StringBuilder accepted = new StringBuilder();
        for (String permission : ACCEPTED_PERMISSIONS) {
            accepted.append("<uses-permission android:name=\"").append(permission).append("\"/>");
        }
        assertEquals(Collections.emptyList(), permissionViolations(permissionsIn(manifestWith(accepted.toString()))));

        for (String tag : Arrays.asList("uses-permission", "uses-permission-sdk-23")) {
            // Without WRITE_EXTERNAL_STORAGE, Android doesn't let the app change the photos.
            for (String permission : Arrays.asList(
                    "android.permission.INTERNET", "android.permission.WRITE_EXTERNAL_STORAGE")) {
                String added = "<" + tag + " android:name=\"" + permission + "\"/>";
                assertNamesOnly(permissionViolations(permissionsIn(manifestWith(accepted + added))), permission);
            }
        }
    }

    private static void assertRejectsDependency(String module, String scope, String dependency) {
        List<String> lines = new ArrayList<>(ACCEPTED_DEPENDENCIES);
        lines.add(module + " " + scope + " " + dependency);
        assertNamesOnly(dependencyViolations(lines), module + ":", scope, dependency);
    }

    /** There is one violation, and its message has every part. */
    private static void assertNamesOnly(List<String> violations, String... parts) {
        assertEquals(violations.toString(), 1, violations.size());
        for (String part : parts) {
            assertTrue(violations + " doesn't name " + part, violations.get(0).contains(part));
        }
    }

    private static List<String> dependencyViolations(List<String> lines) {
        List<String> violations = new ArrayList<>();
        for (String line : lines) {
            if (!ACCEPTED_DEPENDENCIES.contains(line)) {
                String[] parts = line.split(" ", 3);
                violations.add(parts[0] + ": the " + parts[1] + " dependency " + parts[2] + " is not accepted");
            }
        }
        return violations;
    }

    private static List<String> permissionsIn(InputSource manifest) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Element root = factory.newDocumentBuilder().parse(manifest).getDocumentElement();
        assertEquals("manifest", root.getTagName());

        List<String> permissions = new ArrayList<>();
        NodeList elements = root.getElementsByTagName("*");
        for (int i = 0; i < elements.getLength(); i++) {
            Element element = (Element) elements.item(i);
            // Also uses-permission-sdk-23, which asks for it only on newer versions.
            if (element.getTagName().startsWith("uses-permission")) {
                permissions.add(element.getAttributeNS("http://schemas.android.com/apk/res/android", "name"));
            }
        }
        return permissions;
    }

    private static List<String> permissionViolations(List<String> permissions) {
        List<String> violations = new ArrayList<>();
        for (String permission : permissions) {
            if (!ACCEPTED_PERMISSIONS.contains(permission)) {
                violations.add("The permission " + permission + " is not accepted");
            }
        }
        return violations;
    }

    private static InputSource manifestWith(String element) {
        return new InputSource(new StringReader(
                "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"xoom.frame\">"
                        + element + "<application/></manifest>"));
    }

    private static List<String> linesFrom(String property) throws IOException {
        return Files.readAllLines(new File(pathFrom(property)).toPath(), StandardCharsets.UTF_8);
    }

    private static String pathFrom(String property) {
        String path = System.getProperty(property);
        assertNotNull("The build did not pass " + property, path);
        return path;
    }
}
