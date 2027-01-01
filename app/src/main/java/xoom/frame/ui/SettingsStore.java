package xoom.frame.ui;

import android.content.Context;
import android.content.SharedPreferences;
import xoom.frame.core.FrameSettings;

/** Keeps the settings in the tablet, also after a restart or an update of the app. */
public class SettingsStore {
    /** Name of the file. With another one, an update would lose what was chosen. */
    private static final String FILE = "settings";

    private final SharedPreferences saved;

    public SettingsStore(Context context) {
        saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public FrameSettings load() {
        // Everything at once, as the getter of each type fails if another type was saved.
        return FrameSettings.from(saved.getAll());
    }

    public void save(FrameSettings settings) {
        // Not commit(), which would make the screen wait for the disk. What is loaded next already has the changes.
        saved.edit()
                .putBoolean(FrameSettings.ENABLED, settings.enabled)
                .putInt(FrameSettings.START_MINUTE, settings.startMinute)
                .putInt(FrameSettings.END_MINUTE, settings.endMinute)
                .putString(FrameSettings.FOLDER, settings.folder)
                .apply();
    }
}
