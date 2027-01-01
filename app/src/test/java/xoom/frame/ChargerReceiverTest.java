package xoom.frame;

import static org.junit.Assert.assertFalse;

import java.util.List;
import org.junit.Test;
import org.w3c.dom.Document;

/** Checks who hears the charger while the app is closed. */
public class ChargerReceiverTest {
    private static final String CONNECTED = "android.intent.action.ACTION_POWER_CONNECTED";
    private static final String DISCONNECTED = "android.intent.action.ACTION_POWER_DISCONNECTED";

    @Test
    public void hearsTheCharger() throws Exception {
        BuiltApk.assertHears(CONNECTED);
        BuiltApk.assertHears(DISCONNECTED);
    }

    @Test
    public void isNotTheOneThatTurnsTheScreenOn() throws Exception {
        assertDoesNotTurnTheScreenOn(CONNECTED);
        assertDoesNotTurnTheScreenOn(DISCONNECTED);
    }

    private static void assertDoesNotTurnTheScreenOn(String notice) throws Exception {
        Document manifest = BuiltApk.manifest();
        List<String> receivers = BuiltApk.receiversOf(manifest, notice);
        assertFalse("Nobody hears " + notice, receivers.isEmpty());
        for (String receiver : receivers) {
            // The alarm isn't in the manifest: it names this class. One that extends it would turn the screen on too.
            Class<?> type = Class.forName(receiver, false, ChargerReceiverTest.class.getClassLoader());
            assertFalse(receiver + " also hears the alarm", StartReceiver.class.isAssignableFrom(type));
            assertDoesNotHear(manifest, receiver, "android.intent.action.BOOT_COMPLETED");
            assertDoesNotHear(manifest, receiver, "android.intent.action.TIME_SET");
            assertDoesNotHear(manifest, receiver, "android.intent.action.TIMEZONE_CHANGED");
        }
    }

    private static void assertDoesNotHear(Document manifest, String receiver, String notice) {
        assertFalse(receiver + " also hears " + notice, BuiltApk.receiversOf(manifest, notice).contains(receiver));
    }
}
