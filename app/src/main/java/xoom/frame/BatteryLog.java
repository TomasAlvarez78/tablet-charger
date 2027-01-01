package xoom.frame;

import android.content.Context;
import java.io.File;
import java.util.Calendar;
import java.util.List;
import xoom.frame.core.BatteryRecord;
import xoom.frame.power.BatteryFile;
import xoom.frame.power.BatteryReader;
import xoom.frame.ui.SettingsStore;

/** Records the battery in the private space of the app while the frame is enabled. Use it from the main thread only. */
class BatteryLog {
    /** Name of the file. With another one, an update would lose the records. */
    private static final String FILE = "battery.txt";

    /** Shared with the receiver. If Android ends the process it goes back to false, which is right. */
    private static boolean inSight;

    private final Context context;
    private final BatteryFile file;

    BatteryLog(Context context) {
        // The one that a receiver gets can't read the battery.
        this.context = context.getApplicationContext();
        file = new BatteryFile(new File(context.getFilesDir(), FILE));
    }

    /** The app is in sight from now on. Also deletes the old records. */
    void appShown() {
        inSight = true;
        file.trim(System.currentTimeMillis());
        record();
    }

    /** The app is out of sight from now on. */
    void appHidden() {
        inSight = false;
        record();
    }

    /** Called every minute, records only every quarter of an hour. */
    void minuteStarted() {
        if (BatteryRecord.isDue(Calendar.getInstance())) {
            record();
        }
    }

    /** The saved records, in the order they were made. Also while the frame is disabled. */
    List<BatteryRecord> records() {
        return file.read();
    }

    void record() {
        if (!new SettingsStore(context).load().enabled) {
            return;
        }
        BatteryRecord record = BatteryReader.read(context, inSight);
        if (record != null) {
            file.append(record);
        }
    }
}
