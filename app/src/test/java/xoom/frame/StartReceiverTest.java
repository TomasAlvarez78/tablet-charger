package xoom.frame;

import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Checks which notices of Android reach the app while it is closed: those that its manifest asks for. */
public class StartReceiverTest {
    @Test
    public void hearsClockAndZoneChanges() throws Exception {
        BuiltApk.assertHears("android.intent.action.TIME_SET");
        BuiltApk.assertHears("android.intent.action.TIMEZONE_CHANGED");
    }

    @Test
    public void hearsTheEndOfARestart() throws Exception {
        BuiltApk.assertHears("android.intent.action.BOOT_COMPLETED");
        // Without it, Android doesn't send the notice to the app, and nothing fails.
        assertAsksFor("android.permission.RECEIVE_BOOT_COMPLETED");
    }

    /** Only uses-permission counts: Android 4.0.4 ignores uses-permission-sdk-23. */
    private static void assertAsksFor(String permission) throws Exception {
        List<String> asked = new ArrayList<>();
        NodeList elements = BuiltApk.manifest().getElementsByTagName("uses-permission");
        for (int i = 0; i < elements.getLength(); i++) {
            asked.add(((Element) elements.item(i)).getAttributeNS(BuiltApk.ANDROID, "name"));
        }
        assertTrue(permission + " is not in " + asked, asked.contains(permission));
    }
}
