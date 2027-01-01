package xoom.frame;

import android.content.BroadcastReceiver;
import android.content.Context;
import java.util.Calendar;
import xoom.frame.core.PhotoHours;
import xoom.frame.power.ScreenPower;

/** The only place that decides when the frame works. Its hours are set when the app is built. */
class FrameSchedule {
    private static final PhotoHours HOURS = new PhotoHours(BuildConfig.START_MINUTE, BuildConfig.END_MINUTE);

    private FrameSchedule() {
    }

    static boolean isPhotoTime(Calendar now) {
        return HOURS.isPhotoTime(now);
    }

    /** Sets the only alarm, for the next start. It takes the receiver because naming it here would be a cycle. */
    static void scheduleNextStart(Context context, Class<? extends BroadcastReceiver> receiver, Calendar now) {
        ScreenPower.setAlarm(context, receiver, HOURS.nextStart(now).getTimeInMillis());
    }
}
