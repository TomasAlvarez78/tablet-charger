package xoom.frame.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.ContextThemeWrapper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import java.util.List;
import xoom.frame.core.BatteryRecord;
import xoom.frame.core.FolderCount;
import xoom.frame.core.FrameSettings;

/** The settings, over the photos. It tells when something was chosen, and neither saves nor decides anything. */
public class SettingsScreen extends LinearLayout {
    private static final int TEXT_SIZE_SP = 22;
    private static final int SPACE_DP = 32;
    private static final int WARNING_WIDTH_DP = 400;

    private final float density = getResources().getDisplayMetrics().density;
    private final int space = Math.round(SPACE_DP * density);
    private final Switch enabled;
    private final TimePicker start;
    private final TimePicker end;
    private final TextView warning;
    private final FolderList folders;

    /** Starts with those settings and the saved battery records, and runs onChosen after each change. */
    public SettingsScreen(Context context, FrameSettings settings, List<BatteryRecord> records, Runnable onChosen) {
        // Only here, as the theme of the app is an old one, without these controls.
        super(new ContextThemeWrapper(context, android.R.style.Theme_Holo));
        setBackgroundColor(Color.BLACK);
        setPadding(space, space, space, space);
        // Both pickers have the same ids inside, so Android would give one the hours of the other when restoring them.
        setSaveFromParentEnabled(false);

        LinearLayout controls = new LinearLayout(getContext());
        controls.setOrientation(VERTICAL);
        addView(controls, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        enabled = new Switch(getContext());
        enabled.setText("Portarretratos activado");
        enabled.setTextSize(TEXT_SIZE_SP);
        enabled.setChecked(settings.enabled);
        addWrapped(controls, enabled);

        LinearLayout hours = new LinearLayout(getContext());
        hours.setPadding(0, space, 0, 0);
        start = addPicker(hours, "Hora de inicio", settings.startMinute);
        end = addPicker(hours, "Hora de fin", settings.endMinute);
        addWrapped(controls, hours);

        warning = newText(null);
        warning.setTextColor(getResources().getColor(android.R.color.holo_orange_light));
        // About the width of the hours, so that a long warning doesn't take the place of the folders.
        warning.setMaxWidth(Math.round(WARNING_WIDTH_DP * density));
        addWrapped(controls, warning);

        BatteryPanel battery = new BatteryPanel(getContext(), records);
        battery.setPadding(0, space, space, 0);
        // As wide as the hours, and as tall as what they leave. Only it scrolls, so the hours are always in sight.
        controls.addView(battery, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));

        folders = new FolderList(getContext(), settings.folder, onChosen);
        addView(folders, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));

        // Last, because setting the first values would also count as choosing them, one half of an hour at a time.
        enabled.setOnCheckedChangeListener((view, checked) -> onChosen.run());
        start.setOnTimeChangedListener((view, hour, minute) -> onChosen.run());
        end.setOnTimeChangedListener((view, hour, minute) -> onChosen.run());
    }

    public boolean chosenEnabled() {
        return enabled.isChecked();
    }

    /** The start that is on the screen, in minutes of the day. It may not be valid with the end. */
    public int chosenStart() {
        return minuteOf(start);
    }

    public int chosenEnd() {
        return minuteOf(end);
    }

    /** Path inside the storage, like the one in FrameSettings. */
    public String chosenFolder() {
        return folders.chosen();
    }

    /** Shows the folders to choose from. Until then, it says that they are being looked for. */
    public void showFolders(List<FolderCount> found) {
        folders.show(found);
    }

    /** Shows a text next to the hours, or nothing if it is null. */
    public void showWarning(CharSequence text) {
        warning.setText(text);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        super.dispatchTouchEvent(event);
        // All of them, as the others would reach the photos below, and their gear.
        return true;
    }

    private TimePicker addPicker(LinearLayout hours, String label, int minuteOfDay) {
        TimePicker picker = new TimePicker(getContext());
        // Without the focus, touching a number doesn't bring up the keyboard.
        picker.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        picker.setIs24HourView(true);
        picker.setCurrentHour(minuteOfDay / 60);
        picker.setCurrentMinute(minuteOfDay % 60);

        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(VERTICAL);
        column.setPadding(0, 0, space, 0);
        addWrapped(column, newText(label));
        addWrapped(column, picker);
        addWrapped(hours, column);
        return picker;
    }

    private TextView newText(String text) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextSize(TEXT_SIZE_SP);
        return view;
    }

    private static void addWrapped(LinearLayout parent, View child) {
        parent.addView(child, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static int minuteOf(TimePicker picker) {
        return picker.getCurrentHour() * 60 + picker.getCurrentMinute();
    }
}
