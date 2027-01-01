package xoom.frame.core;

import java.util.Calendar;

/** The battery at one moment, as it is saved. It never changes. */
public class BatteryRecord {
    private static final int MINUTES_BETWEEN_RECORDS = 15;
    private static final long MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000;
    private static final int VALUES = 7;

    /** When it was recorded, in UTC milliseconds. */
    public final long timeMs;

    /** Milliseconds since the tablet started, sleep included. Unlike the time, nobody can set it. */
    public final long sinceStartMs;

    /** From 0 to 100. */
    public final int percent;

    /** Whether the wall charger is connected. A USB cable to a computer doesn't count. */
    public final boolean charger;

    /** Whether the app is in sight from this moment on. */
    public final boolean inSight;

    /** Temperature in tenths of a degree Celsius. */
    public final int tenthsOfDegree;

    public final int millivolts;

    public BatteryRecord(long timeMs, long sinceStartMs, int percent, boolean charger, boolean inSight,
            int tenthsOfDegree, int millivolts) {
        this.timeMs = timeMs;
        this.sinceStartMs = sinceStartMs;
        this.percent = percent;
        this.charger = charger;
        this.inSight = inSight;
        this.tenthsOfDegree = tenthsOfDegree;
        this.millivolts = millivolts;
    }

    /** Tells whether the minute of this time is one to record in: 0, 15, 30 or 45. */
    public static boolean isDue(Calendar now) {
        return now.get(Calendar.MINUTE) % MINUTES_BETWEEN_RECORDS == 0;
    }

    /** Tells whether it is more than 30 days old. One from the future isn't: the date of the tablet went back. */
    public boolean isOld(long nowMs) {
        return nowMs - timeMs > MAX_AGE_MS;
    }

    /** The text to save, without a line break. */
    public String toLine() {
        // The last mark shows that the last number is whole.
        return timeMs + ";" + sinceStartMs + ";" + percent + ";" + (charger ? 1 : 0) + ";" + (inSight ? 1 : 0) + ";"
                + tenthsOfDegree + ";" + millivolts + ";";
    }

    /** Reads a text given by toLine(), or gives null if it is damaged or unfinished. */
    public static BatteryRecord fromLine(String line) {
        // The limit keeps the empty text after the last mark.
        String[] values = line.split(";", -1);
        if (values.length != VALUES + 1 || !values[VALUES].isEmpty()) {
            return null;
        }
        try {
            long timeMs = Long.parseLong(values[0]);
            long sinceStartMs = Long.parseLong(values[1]);
            int percent = Integer.parseInt(values[2]);
            int charger = Integer.parseInt(values[3]);
            int inSight = Integer.parseInt(values[4]);
            int tenthsOfDegree = Integer.parseInt(values[5]);
            int millivolts = Integer.parseInt(values[6]);
            if (timeMs < 0 || sinceStartMs < 0 || percent < 0 || percent > 100 || !isFlag(charger) || !isFlag(inSight)
                    || millivolts < 0) {
                return null;
            }
            return new BatteryRecord(timeMs, sinceStartMs, percent, charger == 1, inSight == 1, tenthsOfDegree,
                    millivolts);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isFlag(int value) {
        return value == 0 || value == 1;
    }
}
