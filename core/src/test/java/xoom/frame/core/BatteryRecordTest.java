package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;

/** Uses invented records and fixed times, so that the computer's clock and zone don't matter. */
public class BatteryRecordTest {
    private static final long TIME = 1798823700000L;

    @Test
    public void isDueEveryQuarterOfAnHour() {
        assertDue(true, 10, 0);
        assertDue(false, 10, 14);
        assertDue(true, 10, 15);
        assertDue(false, 10, 16);
        assertDue(true, 10, 30);
        assertDue(true, 10, 45);

        // Every other minute of the day too, midnight included.
        for (int hour = 0; hour < 24; hour++) {
            for (int minute = 0; minute < 60; minute++) {
                assertDue(minute == 0 || minute == 15 || minute == 30 || minute == 45, hour, minute);
            }
        }
    }

    @Test
    public void readsWhatWasSaved() {
        assertReadsTheSame(new BatteryRecord(TIME, 5400000L, 78, true, false, 312, 4050));
        assertReadsTheSame(new BatteryRecord(TIME, 5400000L, 78, false, true, 312, 4050));

        // The ends of the percentage, a temperature below zero, and a tablet that was on for 100 days.
        assertReadsTheSame(new BatteryRecord(TIME, 0, 0, false, false, -15, 3300));
        assertReadsTheSame(new BatteryRecord(TIME, 100L * 24 * 60 * 60 * 1000, 100, true, true, 0, 4200));
    }

    @Test
    public void rejectsDamagedRecords() {
        // Healthy, so that each of the others is rejected only because of its damage.
        assertNotNull(BatteryRecord.fromLine("1798823700000;5400000;78;1;0;312;4050;"));

        assertRejects("");
        assertRejects("this is not a record");
        assertRejects("1798823700000;5400000;many;1;0;312;4050;");
        assertRejects("1798823700000;5400000;;1;0;312;4050;");
        assertRejects("1798823700000;5400000;150;1;0;312;4050;");
        assertRejects("1798823700000;5400000;101;1;0;312;4050;");
        assertRejects("1798823700000;5400000;-1;1;0;312;4050;");

        // One value less, and one more.
        assertRejects("1798823700000;5400000;78;1;0;312;");
        assertRejects("1798823700000;5400000;78;1;0;312;4050;7;");

        // Cut at every place, also in the last number, which would look healthy but is another one.
        String line = new BatteryRecord(TIME, 5400000L, 78, true, false, 312, 4050).toLine();
        for (int length = 0; length < line.length(); length++) {
            assertRejects(line.substring(0, length));
        }
    }

    private static void assertDue(boolean expected, int hour, int minute) {
        for (int second : new int[] {0, 59}) {
            Calendar now = new GregorianCalendar(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"), Locale.ROOT);
            now.clear();
            now.set(2027, Calendar.JANUARY, 1, hour, minute, second);
            assertEquals(hour + ":" + minute + ":" + second, expected, BatteryRecord.isDue(now));
        }
    }

    private static void assertReadsTheSame(BatteryRecord saved) {
        String line = saved.toLine();
        assertFalse("More than one line: " + line, line.contains("\n") || line.contains("\r"));
        BatteryRecord read = BatteryRecord.fromLine(line);
        assertNotNull(line, read);
        assertEquals(line, saved.timeMs, read.timeMs);
        assertEquals(line, saved.sinceStartMs, read.sinceStartMs);
        assertEquals(line, saved.percent, read.percent);
        assertEquals(line, saved.charger, read.charger);
        assertEquals(line, saved.inSight, read.inSight);
        assertEquals(line, saved.tenthsOfDegree, read.tenthsOfDegree);
        assertEquals(line, saved.millivolts, read.millivolts);
    }

    private static void assertRejects(String line) {
        assertNull(line, BatteryRecord.fromLine(line));
    }
}
