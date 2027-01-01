package xoom.frame.power;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.SystemClock;
import xoom.frame.core.BatteryRecord;

/** Reads the battery, from the last notice that Android keeps about it. */
public class BatteryReader {
    private BatteryReader() {
    }

    /**
     * Gives the battery right now, or null if Android has no data. In a receiver of the manifest it needs the
     * application context, as the one that onReceive gets can't be used to read it.
     */
    public static BatteryRecord read(Context context, boolean inSight) {
        // Without a receiver it gives the kept notice and doesn't stay listening.
        Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) {
            return null;
        }
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            return null;
        }
        // Only the wall charger, as a USB cable to a computer doesn't count.
        boolean charger = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) == BatteryManager.BATTERY_PLUGGED_AC;
        return new BatteryRecord(System.currentTimeMillis(), SystemClock.elapsedRealtime(), level * 100 / scale,
                charger, inSight, battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0),
                battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0));
    }
}
