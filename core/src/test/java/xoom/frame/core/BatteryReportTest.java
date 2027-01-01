package xoom.frame.core;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;

/** Uses invented records and fixed times, so that the computer's clock doesn't matter. */
public class BatteryReportTest {
    private static final long MINUTE = 60 * 1000L;
    private static final String TOO_LITTLE = "todavía no hay datos suficientes";

    @Test
    public void separatesUseFromCharging() {
        Log log = new Log().inUse(120, 80, 68).charging(120, 68, 92).record(92, false, true);

        assertAverages(log, "baja 6,0 % por hora", "sube 12,0 % por hora", TOO_LITTLE);
    }

    @Test
    public void weighsEachStretchByItsHours() {
        // The average of both averages would be 3.0.
        Log log = new Log().inUse(180, 80, 68).asleep(60, 68).inUse(60, 68, 66).record(66, false, false);

        assertAverages(log, "baja 3,5 % por hora", TOO_LITTLE, TOO_LITTLE);
    }

    @Test
    public void measuresTheNight() {
        Log evening = new Log().charging(120, 68, 92).inUse(120, 92, 80).record(80, false, true);
        assertAverages(evening, "baja 6,0 % por hora", "sube 12,0 % por hora", TOO_LITTLE);

        // From 23:05 to 8:05, without any record in between.
        Log night = new Log().charging(120, 68, 92).inUse(120, 92, 80).asleep(540, 80).record(71, false, true);
        assertAverages(night, "baja 6,0 % por hora", "sube 12,0 % por hora", "baja 1,0 % por hora");
    }

    @Test
    public void ignoresChargingOutOfSight() {
        Log log = new Log().inUse(120, 80, 68).asleep(180, 68);
        log.record(65, true, false).pass(120);
        log.asleep(180, 89).record(86, false, true);

        assertAverages(log, "baja 6,0 % por hora", TOO_LITTLE, "baja 1,0 % por hora");
    }

    @Test
    public void ignoresAShortCut() {
        // Each half of the charge has its own pace, so that leaving one out would show.
        Log log = new Log().inUse(120, 52, 40).charging(120, 40, 60);
        log.record(60, false, true).pass(2);
        log.charging(120, 59, 87).record(87, true, true);
        assertAverages(log, "baja 6,0 % por hora", "sube 12,0 % por hora", TOO_LITTLE);

        // 30 minutes are enough for a stretch, and 29 aren't, however many there are.
        Log enough = new Log();
        Log tooShort = new Log();
        for (int i = 0; i < 6; i++) {
            enough.inUse(30, 80, 77).asleep(1, 77);
            tooShort.inUse(29, 80, 77).asleep(1, 77);
        }
        assertAverages(enough, "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);
        assertAverages(tooShort, TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);
    }

    @Test
    public void ignoresAFullBattery() {
        Log log = new Log().charging(120, 75, 99).record(99, true, true).pass(15);
        log.charging(180, 100, 100).record(100, true, true);

        assertAverages(log, TOO_LITTLE, "sube 12,0 % por hora", TOO_LITTLE);
    }

    @Test
    public void ignoresAClockChange() {
        for (long minutes : new long[] {2, 60, 24 * 60, -2, -60, -24 * 60}) {
            Log log = new Log().inUse(120, 80, 68).record(68, false, true).pass(15);
            log.timeMs += minutes * MINUTE;
            log.inUse(120, 63, 51).record(51, false, true);

            assertAverages(log, "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);
        }
    }

    @Test
    public void ignoresATimeZoneChange() {
        // From 10:00 in Buenos Aires. Two hours later it is already midnight in Tokyo.
        Log log = new Log();
        log.timeMs = timeAt("America/Argentina/Buenos_Aires", 10);
        log.inUse(120, 80, 68);
        log.timeMs = timeAt("Asia/Tokyo", 24);
        log.inUse(120, 68, 56).asleep(540, 56).record(47, false, true);

        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : new String[] {"America/Argentina/Buenos_Aires", "Asia/Tokyo"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                assertAverages(log, "baja 6,0 % por hora", TOO_LITTLE, "baja 1,0 % por hora");
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    public void ignoresARestart() {
        Log inUse = new Log().inUse(120, 80, 68).record(68, false, true).pass(15);
        inUse.sinceStartMs = MINUTE;
        inUse.inUse(120, 63, 51).record(51, false, true);
        assertAverages(inUse, "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);

        // Asleep, 10 minutes after starting. By the morning it has been on again for longer than that.
        Log asleep = new Log();
        asleep.sinceStartMs = 10 * MINUTE;
        asleep.asleep(540, 80);
        asleep.sinceStartMs = 500 * MINUTE;
        asleep.record(71, false, true);
        assertAverages(asleep, TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);
    }

    @Test
    public void ignoresAGapInUse() {
        Log inUse = new Log().inUse(120, 90, 78).record(78, false, true).pass(180);
        inUse.inUse(120, 48, 36).record(36, false, true);
        assertAverages(inUse, "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);

        Log charging = new Log().charging(120, 20, 44).record(44, true, true).pass(180);
        charging.charging(120, 50, 74).record(74, true, true);
        assertAverages(charging, TOO_LITTLE, "sube 12,0 % por hora", TOO_LITTLE);

        // 20 minutes are not a gap, and 21 are.
        assertAverages(everySoManyMinutes(20), "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);
        assertAverages(everySoManyMinutes(21), TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);

        // A gap ends the stretch: these are many short ones, not a long one.
        Log cut = new Log();
        for (int i = 0; i < 8; i++) {
            cut.record(80 - 2 * i, false, true).pass(20).record(78 - 2 * i, false, true).pass(21);
        }
        assertAverages(cut, TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);
    }

    @Test
    public void saysEachAverage() {
        Log log = new Log().inUse(600, 90, 29).charging(180, 29, 66).asleep(540, 66).record(66, false, true);

        // The comma doesn't depend on the language of the tablet.
        Locale original = Locale.getDefault();
        try {
            for (Locale locale : new Locale[] {Locale.US, new Locale("es", "AR")}) {
                Locale.setDefault(locale);
                assertEquals(
                        Arrays.asList(
                                "En uso: baja 6,1 % por hora",
                                "Al cargar, en uso: sube 12,3 % por hora",
                                "Dormida o fuera de la app: no cambia"),
                        BatteryReport.averages(log.records));
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    public void saysWhenChargingLosesBattery() {
        Log log = new Log().charging(180, 50, 44).record(44, true, true);

        assertEquals("Al cargar, en uso: baja 2,0 % por hora", BatteryReport.averages(log.records).get(1));
    }

    @Test
    public void asksForTwoHoursOfData() {
        assertAverages(new Log(), TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);

        // The stretch of 20 minutes doesn't count, so it doesn't help to reach the 2 hours.
        Log almost = new Log().inUse(60, 80, 74).asleep(1, 74).inUse(20, 74, 72).asleep(1, 72);
        almost.inUse(59, 72, 66).record(66, false, false);
        assertAverages(almost, TOO_LITTLE, TOO_LITTLE, TOO_LITTLE);

        Log enough = new Log().inUse(60, 80, 74).asleep(1, 74).inUse(60, 74, 68).record(68, false, false);
        assertAverages(enough, "baja 6,0 % por hora", TOO_LITTLE, TOO_LITTLE);
    }

    @Test
    public void saysOneRecord() {
        long timeMs = timeAt("America/Argentina/Buenos_Aires", 14) + 15 * MINUTE;
        BatteryRecord with = new BatteryRecord(timeMs, 300 * MINUTE, 78, true, true, 312, 4050);
        BatteryRecord without = new BatteryRecord(timeMs, 300 * MINUTE, 78, false, true, 312, 4050);

        Locale original = Locale.getDefault();
        try {
            for (Locale locale : new Locale[] {Locale.US, new Locale("es", "AR")}) {
                Locale.setDefault(locale);
                assertLatest(Arrays.asList(with), "01/01 14:15 · 78 % · con cargador · 31,2 °C · 4,05 V");
                assertLatest(Arrays.asList(without), "01/01 14:15 · 78 % · sin cargador · 31,2 °C · 4,05 V");
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    public void listsTheLastTwentyNewestFirst() {
        Log log = new Log();
        log.timeMs = timeAt("America/Argentina/Buenos_Aires", 14);
        for (int minute = 0; minute < 25; minute++) {
            log.record(80 - minute, false, true).pass(1);
        }

        String[] expected = new String[20];
        for (int i = 0; i < 20; i++) {
            expected[i] = "01/01 14:" + (i < 15 ? "" : "0") + (24 - i) + " · " + (56 + i)
                    + " % · sin cargador · 25,0 °C · 3,90 V";
        }
        assertLatest(log.records, expected);
    }

    @Test
    public void saysThereAreNoRecords() {
        assertLatest(new ArrayList<BatteryRecord>(), "Todavía no hay anotaciones");
    }

    /** Six pairs of records in use, losing 2 % in each. */
    private static Log everySoManyMinutes(int minutes) {
        Log log = new Log();
        for (int i = 0; i <= 6; i++) {
            log.record(80 - 2 * i, false, true).pass(minutes);
        }
        return log;
    }

    private static long timeAt(String zone, int hour) {
        Calendar calendar = new GregorianCalendar(TimeZone.getTimeZone(zone), Locale.ROOT);
        calendar.clear();
        calendar.set(2027, Calendar.JANUARY, 1, hour, 0, 0);
        return calendar.getTimeInMillis();
    }

    private static void assertAverages(Log log, String inUse, String charging, String asleep) {
        assertEquals(
                Arrays.asList(
                        "En uso: " + inUse, "Al cargar, en uso: " + charging, "Dormida o fuera de la app: " + asleep),
                BatteryReport.averages(log.records));
    }

    /** The texts show the time of the tablet, so this sets its time zone. */
    private static void assertLatest(List<BatteryRecord> records, String... expected) {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"));
            assertEquals(Arrays.asList(expected), BatteryReport.latest(records));
        } finally {
            TimeZone.setDefault(original);
        }
    }

    /** Adds records the way the app does. Each part lasts until the next record, which has to follow it. */
    private static class Log {
        final List<BatteryRecord> records = new ArrayList<>();
        long timeMs = 1798823700000L;
        long sinceStartMs = 300 * MINUTE;

        Log inUse(int minutes, int from, int to) {
            return inSight(false, minutes, from, to);
        }

        Log charging(int minutes, int from, int to) {
            return inSight(true, minutes, from, to);
        }

        /** Without the charger, and without records until it ends. */
        Log asleep(int minutes, int from) {
            return record(from, false, false).pass(minutes);
        }

        Log record(int percent, boolean charger, boolean inSight) {
            records.add(new BatteryRecord(timeMs, sinceStartMs, percent, charger, inSight, 250, 3900));
            return this;
        }

        Log pass(int minutes) {
            timeMs += minutes * MINUTE;
            sinceStartMs += minutes * MINUTE;
            return this;
        }

        private Log inSight(boolean charger, int minutes, int from, int to) {
            for (int minute = 0; minute < minutes; minute += 15) {
                record(from + (to - from) * minute / minutes, charger, true).pass(Math.min(15, minutes - minute));
            }
            return this;
        }
    }
}
