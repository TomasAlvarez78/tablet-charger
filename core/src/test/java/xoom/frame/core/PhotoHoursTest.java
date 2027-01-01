package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;

/** Uses fixed dates in explicit zones, so that the computer's clock and zone don't matter. */
public class PhotoHoursTest {
    /** Its clock never changes. */
    private static final String BUENOS_AIRES = "America/Argentina/Buenos_Aires";
    /** In 2026, March 8 has 23 hours and November 1 has 25: the clock changes at 2:00. */
    private static final String NEW_YORK = "America/New_York";

    private final PhotoHours hours = new PhotoHours(8 * 60, 23 * 60);

    @Test
    public void startsAtEightAndEndsAtTwentyThree() {
        // A Thursday, a Sunday, and the two days when New York changes its clock.
        assertEdges(BUENOS_AIRES, "2026-12-31");
        assertEdges(BUENOS_AIRES, "2027-01-03");
        assertEdges(NEW_YORK, "2026-03-08");
        assertEdges(NEW_YORK, "2026-11-01");

        // The same instant is photo time in one zone and not in the other.
        Calendar evening = at(BUENOS_AIRES, "2026-07-15 23:30:00.000");
        Calendar sameInstant = at(NEW_YORK, "2026-07-15 22:30:00.000");
        assertEquals(evening.getTimeInMillis(), sameInstant.getTimeInMillis());
        assertPhotoTime(false, evening);
        assertPhotoTime(true, sameInstant);
    }

    @Test
    public void midnightIsNotPhotoTime() {
        for (String zone : new String[] {BUENOS_AIRES, NEW_YORK}) {
            assertPhotoTime(false, at(zone, "2026-12-31 23:59:59.000"));
            assertPhotoTime(false, at(zone, "2026-12-31 23:59:59.999"));
            assertPhotoTime(false, at(zone, "2027-01-01 00:00:00.000"));
            assertPhotoTime(false, at(zone, "2027-01-01 00:00:00.001"));
        }
    }

    @Test
    public void nextStartIsTodayBeforeEight() {
        assertNextStart(BUENOS_AIRES, "2026-12-30 00:00:00.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-30 01:00:00.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-30 07:59:59.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-30 07:59:59.999", "2026-12-30 08:00:00.000");

        // Before and after the clock changes, on the same day.
        assertNextStart(NEW_YORK, "2026-03-08 01:00:00.000", "2026-03-08 08:00:00.000");
        assertNextStart(NEW_YORK, "2026-03-08 07:59:59.999", "2026-03-08 08:00:00.000");
        assertNextStart(NEW_YORK, "2026-11-01 00:30:00.000", "2026-11-01 08:00:00.000");
        assertNextStart(NEW_YORK, "2026-11-01 07:59:59.999", "2026-11-01 08:00:00.000");
    }

    @Test
    public void nextStartIsTomorrowFromEight() {
        assertNextStart(BUENOS_AIRES, "2026-12-29 08:00:00.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-29 08:00:00.001", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-29 15:00:00.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-29 15:42:17.345", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-29 23:30:00.000", "2026-12-30 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-29 23:59:59.999", "2026-12-30 08:00:00.000");

        // Months of 30, 31 and 28 days, and a leap year.
        assertNextStart(BUENOS_AIRES, "2026-04-30 23:30:00.000", "2026-05-01 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-07-30 23:30:00.000", "2026-07-31 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-07-31 23:30:00.000", "2026-08-01 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2027-02-28 23:30:00.000", "2027-03-01 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2028-02-28 23:30:00.000", "2028-02-29 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2028-02-29 23:30:00.000", "2028-03-01 08:00:00.000");

        // Still at 8:00 on the clock, although 23 or 25 hours went by.
        assertNextStart(NEW_YORK, "2026-03-07 08:00:00.000", "2026-03-08 08:00:00.000");
        assertHoursToNextStart(23, at(NEW_YORK, "2026-03-07 08:00:00.000"));
        assertNextStart(NEW_YORK, "2026-03-08 08:00:00.000", "2026-03-09 08:00:00.000");
        assertHoursToNextStart(24, at(NEW_YORK, "2026-03-08 08:00:00.000"));
        assertNextStart(NEW_YORK, "2026-10-31 08:00:00.000", "2026-11-01 08:00:00.000");
        assertHoursToNextStart(25, at(NEW_YORK, "2026-10-31 08:00:00.000"));
        assertNextStart(NEW_YORK, "2026-11-01 08:00:00.000", "2026-11-02 08:00:00.000");
        assertHoursToNextStart(24, at(NEW_YORK, "2026-11-01 08:00:00.000"));
    }

    @Test
    public void nextStartCrossesTheYear() {
        assertNextStart(BUENOS_AIRES, "2026-12-31 07:59:59.999", "2026-12-31 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-31 08:00:00.000", "2027-01-01 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2026-12-31 23:30:00.000", "2027-01-01 08:00:00.000");
        assertNextStart(NEW_YORK, "2026-12-31 23:30:00.000", "2027-01-01 08:00:00.000");
        assertNextStart(BUENOS_AIRES, "2027-01-01 00:00:00.000", "2027-01-01 08:00:00.000");
    }

    @Test
    public void acceptsOnlyAnEndAfterTheStart() {
        assertValid(true, 8 * 60, 23 * 60);
        assertValid(true, 0, 23 * 60 + 59);
        assertValid(true, 8 * 60, 8 * 60 + 1);

        assertValid(false, 8 * 60, 8 * 60);
        assertValid(false, 23 * 60, 8 * 60);

        // Outside the day: before 0:00, and from 24:00.
        assertValid(false, -1, 23 * 60);
        assertValid(false, 8 * 60, 24 * 60);
        assertValid(false, 24 * 60, 25 * 60);
    }

    @Test
    public void explainsWhichHoursStillApply() {
        PhotoHours lastValid = new PhotoHours(9 * 60 + 5, 21 * 60);

        assertEquals(
                "La hora de fin tiene que ser posterior a la de inicio. Sigue valiendo de 9:05 a 21:00.",
                lastValid.stillApplyText());
    }

    private static void assertValid(boolean expected, int startMinute, int endMinute) {
        assertEquals(startMinute + " to " + endMinute, expected, PhotoHours.areValid(startMinute, endMinute));
    }

    private void assertEdges(String zone, String day) {
        assertPhotoTime(false, at(zone, day + " 07:59:59.000"));
        assertPhotoTime(false, at(zone, day + " 07:59:59.999"));
        assertPhotoTime(true, at(zone, day + " 08:00:00.000"));
        assertPhotoTime(true, at(zone, day + " 08:00:00.001"));
        assertPhotoTime(true, at(zone, day + " 15:00:00.000"));
        assertPhotoTime(true, at(zone, day + " 22:59:59.000"));
        assertPhotoTime(true, at(zone, day + " 22:59:59.999"));
        assertPhotoTime(false, at(zone, day + " 23:00:00.000"));
        assertPhotoTime(false, at(zone, day + " 23:00:00.001"));
    }

    private void assertPhotoTime(boolean expected, Calendar now) {
        Calendar before = (Calendar) now.clone();
        assertEquals(text(now), expected, hours.isPhotoTime(now));
        assertEquals("The time received changed", before, now);
    }

    private void assertNextStart(String zone, String from, String expected) {
        Calendar now = at(zone, from);
        Calendar before = (Calendar) now.clone();
        Calendar start = hours.nextStart(now);

        String message = "From " + from + " in " + zone;
        assertEquals(message, expected, text(start));
        assertEquals(message, at(zone, expected).getTimeInMillis(), start.getTimeInMillis());
        assertEquals(message, TimeZone.getTimeZone(zone), start.getTimeZone());
        assertNotSame(message, now, start);
        assertEquals(message + ", the time received changed", before, now);
    }

    private void assertHoursToNextStart(int expected, Calendar now) {
        long millis = hours.nextStart(now).getTimeInMillis() - now.getTimeInMillis();
        assertEquals("From " + text(now), expected * 60 * 60 * 1000L, millis);
    }

    /** @param time such as "2026-12-31 23:30:00.000", on the clock of that zone */
    private static Calendar at(String zone, String time) {
        String[] parts = time.split("[- :.]");
        int[] numbers = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            numbers[i] = Integer.parseInt(parts[i]);
        }
        Calendar calendar = new GregorianCalendar(TimeZone.getTimeZone(zone), Locale.ROOT);
        calendar.clear();
        calendar.set(numbers[0], numbers[1] - 1, numbers[2], numbers[3], numbers[4], numbers[5]);
        calendar.set(Calendar.MILLISECOND, numbers[6]);
        // An unknown zone or a time that the clock skips would otherwise change without notice.
        assertEquals(time, text(calendar));
        assertEquals(zone, calendar.getTimeZone().getID());
        return calendar;
    }

    private static String text(Calendar calendar) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);
        format.setTimeZone(calendar.getTimeZone());
        return format.format(calendar.getTime());
    }
}
