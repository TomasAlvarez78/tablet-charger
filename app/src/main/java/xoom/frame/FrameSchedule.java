package xoom.frame;

import android.content.BroadcastReceiver;
import android.content.Context;
import java.util.Calendar;
import xoom.frame.core.FrameSettings;
import xoom.frame.core.PhotoHours;
import xoom.frame.power.ScreenPower;

/** The only place that decides when the frame works, with the settings it receives. */
class FrameSchedule {
    private FrameSchedule() {
    }

    /** Never while the frame is disabled. */
    static boolean isPhotoTime(FrameSettings settings, Calendar now) {
        return settings.enabled && hoursOf(settings).isPhotoTime(now);
    }

    /** Gives the first start after now, or null while the frame is disabled. */
    static Calendar nextStart(FrameSettings settings, Calendar now) {
        return settings.enabled ? hoursOf(settings).nextStart(now) : null;
    }

    /**
     * Sets the only alarm, for the next start, or cancels it if there is none. It takes the receiver because naming it
     * here would be a cycle.
     */
    static void scheduleNextStart(
            Context context, Class<? extends BroadcastReceiver> receiver, FrameSettings settings, Calendar now) {
        Calendar start = nextStart(settings, now);
        if (start == null) {
            ScreenPower.cancelAlarm(context, receiver);
        } else {
            ScreenPower.setAlarm(context, receiver, start.getTimeInMillis());
        }
    }

    private static PhotoHours hoursOf(FrameSettings settings) {
        return new PhotoHours(settings.startMinute, settings.endMinute);
    }
}
