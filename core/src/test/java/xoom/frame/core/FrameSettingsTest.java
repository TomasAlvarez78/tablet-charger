package xoom.frame.core;

import static org.junit.Assert.assertEquals;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class FrameSettingsTest {
    private static final int EIGHT = 8 * 60;
    private static final int NINE_THIRTY = 9 * 60 + 30;
    private static final int TWENTY_ONE = 21 * 60;
    private static final int TWENTY_THREE = 23 * 60;
    private static final String INITIAL_FOLDER = "DCIM/MarcoFotos";
    private static final String OTHER_FOLDER = "Pictures/Viajes";

    @Test
    public void startsWithTheInitialValues() {
        assertSettings(true, EIGHT, TWENTY_THREE, INITIAL_FOLDER, FrameSettings.INITIAL);
        assertSettings(true, EIGHT, TWENTY_THREE, INITIAL_FOLDER,
                FrameSettings.from(Collections.<String, Object>emptyMap()));
    }

    @Test
    public void readsWhatWasSaved() {
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, FrameSettings.from(chosen()));
    }

    @Test
    public void replacesDamagedValues() {
        // Any damaged hour brings back both initial ones, and the rest stays as it was saved.
        assertInitialHoursWith(FrameSettings.START_MINUTE, "9:30");
        assertInitialHoursWith(FrameSettings.END_MINUTE, "21:00");
        assertInitialHoursWith(FrameSettings.END_MINUTE, 9 * 60);
        assertInitialHoursWith(FrameSettings.END_MINUTE, 24 * 60);
        assertInitialHoursWith(FrameSettings.START_MINUTE, null);
        assertInitialHoursWith(FrameSettings.END_MINUTE, null);

        assertSettings(true, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, chosenWith(FrameSettings.ENABLED, "false"));
        assertSettings(true, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, chosenWith(FrameSettings.ENABLED, null));
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, INITIAL_FOLDER, chosenWith(FrameSettings.FOLDER, 7));
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, INITIAL_FOLDER, chosenWith(FrameSettings.FOLDER, null));
    }

    @Test
    public void changesOnlyTheSwitch() {
        FrameSettings enabled = chosenWith(FrameSettings.ENABLED, true);

        FrameSettings disabled = enabled.withEnabled(false);
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, disabled);
        assertSettings(true, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, disabled.withEnabled(true));
    }

    @Test
    public void changesOnlyTheFolder() {
        FrameSettings disabled = FrameSettings.from(chosen());
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, "DCIM/Camera", disabled.withFolder("DCIM/Camera"));

        FrameSettings enabled = chosenWith(FrameSettings.ENABLED, true);
        assertSettings(true, NINE_THIRTY, TWENTY_ONE, "DCIM/Camera", enabled.withFolder("DCIM/Camera"));
    }

    @Test
    public void keepsTheLastValidHours() {
        FrameSettings settings = FrameSettings.from(chosen());

        settings = settings.withHours(NINE_THIRTY, NINE_THIRTY);
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, settings);
        settings = settings.withHours(NINE_THIRTY, 9 * 60);
        assertSettings(false, NINE_THIRTY, TWENTY_ONE, OTHER_FOLDER, settings);
        settings = settings.withHours(NINE_THIRTY, 20 * 60);
        assertSettings(false, NINE_THIRTY, 20 * 60, OTHER_FOLDER, settings);
    }

    /** Every value differs from its initial one. */
    private static Map<String, Object> chosen() {
        Map<String, Object> saved = new HashMap<>();
        saved.put(FrameSettings.ENABLED, false);
        saved.put(FrameSettings.START_MINUTE, NINE_THIRTY);
        saved.put(FrameSettings.END_MINUTE, TWENTY_ONE);
        saved.put(FrameSettings.FOLDER, OTHER_FOLDER);
        return saved;
    }

    /** @param value null if it is missing */
    private static FrameSettings chosenWith(String key, Object value) {
        Map<String, Object> saved = chosen();
        if (value == null) {
            saved.remove(key);
        } else {
            saved.put(key, value);
        }
        return FrameSettings.from(saved);
    }

    private static void assertInitialHoursWith(String key, Object value) {
        assertSettings(false, EIGHT, TWENTY_THREE, OTHER_FOLDER, chosenWith(key, value));
    }

    private static void assertSettings(
            boolean enabled, int startMinute, int endMinute, String folder, FrameSettings actual) {
        assertEquals("enabled", enabled, actual.enabled);
        assertEquals("startMinute", startMinute, actual.startMinute);
        assertEquals("endMinute", endMinute, actual.endMinute);
        assertEquals("folder", folder, actual.folder);
    }
}
