package xoom.frame;

import static org.junit.Assert.assertEquals;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;

/** Checks the hours that the app was built with. It fails on purpose in a build with test hours. */
public class FrameScheduleTest {
    @Test
    public void usesTheRealHours() {
        assertPhotoTime(false, 7, 59);
        assertPhotoTime(true, 8, 0);
        assertPhotoTime(true, 22, 59);
        assertPhotoTime(false, 23, 0);
    }

    private static void assertPhotoTime(boolean expected, int hour, int minute) {
        // A fixed date and zone, so that the computer's clock and zone don't matter.
        Calendar now = new GregorianCalendar(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"), Locale.ROOT);
        now.clear();
        now.set(2026, Calendar.DECEMBER, 31, hour, minute, 0);
        assertEquals("Photo time at " + hour + ":" + minute, expected, FrameSchedule.isPhotoTime(now));
    }
}
