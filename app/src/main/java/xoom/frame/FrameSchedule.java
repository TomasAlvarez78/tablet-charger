package xoom.frame;

import java.util.Calendar;
import xoom.frame.core.PhotoHours;

/** The only place that decides when the frame works. Its hours are set when the app is built. */
class FrameSchedule {
    private static final PhotoHours HOURS = new PhotoHours(BuildConfig.START_MINUTE, BuildConfig.END_MINUTE);

    private FrameSchedule() {
    }

    static boolean isPhotoTime(Calendar now) {
        return HOURS.isPhotoTime(now);
    }
}
