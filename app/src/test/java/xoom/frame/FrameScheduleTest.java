package xoom.frame;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;
import xoom.frame.core.FrameSettings;

/** Checks that the schedule follows the settings it receives. */
public class FrameScheduleTest {
    @Test
    public void usesTheInitialHours() {
        assertPhotoTime(false, FrameSettings.INITIAL, 7, 59);
        assertPhotoTime(true, FrameSettings.INITIAL, 8, 0);
        assertPhotoTime(true, FrameSettings.INITIAL, 22, 59);
        assertPhotoTime(false, FrameSettings.INITIAL, 23, 0);
    }

    @Test
    public void usesTheChosenHours() {
        FrameSettings chosen = FrameSettings.INITIAL.withHours(9 * 60 + 30, 21 * 60 + 15);

        assertPhotoTime(false, chosen, 9, 29);
        assertPhotoTime(true, chosen, 9, 30);
        assertPhotoTime(true, chosen, 21, 14);
        assertPhotoTime(false, chosen, 21, 15);
        assertEquals("The next start is the chosen one", at(9, 30), FrameSchedule.nextStart(chosen, at(9, 29)));
    }

    @Test
    public void doesNothingWhenDisabled() {
        FrameSettings disabled = FrameSettings.INITIAL.withHours(8 * 60, 23 * 60).withEnabled(false);

        assertPhotoTime(false, disabled, 12, 0);
        assertNull("There is no next start", FrameSchedule.nextStart(disabled, at(12, 0)));
    }

    private static void assertPhotoTime(boolean expected, FrameSettings settings, int hour, int minute) {
        assertEquals("Photo time at " + hour + ":" + minute, expected,
                FrameSchedule.isPhotoTime(settings, at(hour, minute)));
    }

    private static Calendar at(int hour, int minute) {
        // A fixed date and zone, so that the computer's clock and zone don't matter.
        Calendar time = new GregorianCalendar(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"), Locale.ROOT);
        time.clear();
        time.set(2026, Calendar.DECEMBER, 31, hour, minute, 0);
        return time;
    }
}
