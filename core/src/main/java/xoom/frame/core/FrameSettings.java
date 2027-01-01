package xoom.frame.core;

import java.util.Map;

/** What was chosen in the settings. It never changes: each change gives a copy. */
public class FrameSettings {
    /** Names of the saved values: a Boolean, two Integers and a String. */
    public static final String ENABLED = "enabled";
    public static final String START_MINUTE = "startMinute";
    public static final String END_MINUTE = "endMinute";
    public static final String FOLDER = "folder";

    /** What applies until someone chooses. */
    public static final FrameSettings INITIAL = new FrameSettings(true, 8 * 60, 23 * 60, "DCIM/MarcoFotos");

    public final boolean enabled;

    /** Minutes of the day, always valid for PhotoHours. */
    public final int startMinute;
    public final int endMinute;

    /** Path of the photo folder inside the storage of the tablet. */
    public final String folder;

    private FrameSettings(boolean enabled, int startMinute, int endMinute, String folder) {
        this.enabled = enabled;
        this.startMinute = startMinute;
        this.endMinute = endMinute;
        this.folder = folder;
    }

    /** Reads the saved values. Each one that is missing or damaged takes its initial value. */
    public static FrameSettings from(Map<String, ?> saved) {
        Object enabled = saved.get(ENABLED);
        Object start = saved.get(START_MINUTE);
        Object end = saved.get(END_MINUTE);
        Object folder = saved.get(FOLDER);

        FrameSettings settings = new FrameSettings(
                enabled instanceof Boolean ? (Boolean) enabled : INITIAL.enabled,
                INITIAL.startMinute,
                INITIAL.endMinute,
                folder instanceof String ? (String) folder : INITIAL.folder);
        // Together: one saved hour with the other initial one would be hours that nobody chose.
        return start instanceof Integer && end instanceof Integer
                ? settings.withHours((Integer) start, (Integer) end)
                : settings;
    }

    public FrameSettings withEnabled(boolean newEnabled) {
        return new FrameSettings(newEnabled, startMinute, endMinute, folder);
    }

    /** Gives the same settings if the hours aren't valid, so that the last valid ones still apply. */
    public FrameSettings withHours(int newStartMinute, int newEndMinute) {
        return PhotoHours.areValid(newStartMinute, newEndMinute)
                ? new FrameSettings(enabled, newStartMinute, newEndMinute, folder)
                : this;
    }

    public FrameSettings withFolder(String newFolder) {
        return new FrameSettings(enabled, startMinute, endMinute, newFolder);
    }
}
