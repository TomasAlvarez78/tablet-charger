package xoom.frame;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;
import xoom.frame.core.FrameSettings;
import xoom.frame.power.ScreenPower;
import xoom.frame.ui.SettingsStore;

/** Hears the alarm that starts photo time, the end of a restart, and the changes of clock or time zone. */
public class StartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        FrameSettings settings = new SettingsStore(context).load();
        Calendar now = Calendar.getInstance();
        // First, so that nothing that fails later leaves the tablet without its next start.
        FrameSchedule.scheduleNextStart(context, StartReceiver.class, settings, now);

        String action = intent.getAction();
        boolean clockChanged = Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action);
        // An alarm left in the past by a clock change rings at once, maybe at night.
        if (clockChanged || !FrameSchedule.isPhotoTime(settings, now)) {
            return;
        }
        // Before opening the app, as the tablet may go back to sleep when this method ends.
        ScreenPower.turnOn(context);
        // Asks Android for the activity because MainActivity already uses this class, and naming it would be a cycle.
        context.startActivity(context.getPackageManager().getLaunchIntentForPackage(context.getPackageName()));
    }
}
