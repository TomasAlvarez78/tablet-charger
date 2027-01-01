package xoom.frame;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.BroadcastReceiver;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Checks which notices of Android reach the app while it is closed: those that its manifest asks for. */
public class StartReceiverTest {
    @Test
    public void hearsClockAndZoneChanges() throws Exception {
        assertHears("android.intent.action.TIME_SET");
        assertHears("android.intent.action.TIMEZONE_CHANGED");
    }

    @Test
    public void hearsTheEndOfARestart() throws Exception {
        assertHears("android.intent.action.BOOT_COMPLETED");
        // Without it, Android doesn't send the notice to the app, and nothing fails.
        assertAsksFor("android.permission.RECEIVE_BOOT_COMPLETED");
    }

    private static void assertHears(String notice) throws Exception {
        List<String> receivers = receiversOf(BuiltApk.manifest(), notice);
        assertFalse("No enabled receiver hears " + notice, receivers.isEmpty());
        for (String receiver : receivers) {
            // A manifest that names a missing class builds and installs, but the app fails when the notice comes.
            assertTrue("The APK does not define " + receiver, BuiltApk.definedClasses().contains(receiver));
            Class<?> type = Class.forName(receiver, false, StartReceiverTest.class.getClassLoader());
            assertTrue(receiver + " is not a receiver", BroadcastReceiver.class.isAssignableFrom(type));
        }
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

    /** The classes of the enabled receivers that hear the notice. */
    private static List<String> receiversOf(Document manifest, String notice) {
        List<String> found = new ArrayList<>();
        NodeList actions = manifest.getElementsByTagName("action");
        for (int i = 0; i < actions.getLength(); i++) {
            Element action = (Element) actions.item(i);
            Element filter = (Element) action.getParentNode();
            Element receiver = (Element) filter.getParentNode();
            if (action.getAttributeNS(BuiltApk.ANDROID, "name").equals(notice)
                    && receiver.getTagName().equals("receiver")
                    && !receiver.getAttributeNS(BuiltApk.ANDROID, "enabled").equals("false")
                    // These notices bring no data, so a filter that asks for some never hears them.
                    && filter.getElementsByTagName("data").getLength() == 0) {
                found.add(BuiltApk.className(manifest, receiver.getAttributeNS(BuiltApk.ANDROID, "name")));
            }
        }
        return found;
    }
}
