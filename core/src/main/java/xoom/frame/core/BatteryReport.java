package xoom.frame.core;

import java.util.Arrays;
import java.util.List;

/** Sums up the battery records in the texts that the settings show. */
public class BatteryReport {
    private static final long MINUTE_MS = 60L * 1000;
    private static final long HOUR_MS = 60 * MINUTE_MS;
    private static final long MAX_CLOCK_DIFFERENCE_MS = MINUTE_MS;
    private static final long MAX_GAP_IN_SIGHT_MS = 20 * MINUTE_MS;
    private static final int FULL = 100;

    private BatteryReport() {
    }

    /**
     * Gives three texts with how much the battery changes per hour: in use, charging while in use, and asleep or out of
     * the app. The records go in the order they were saved.
     */
    public static List<String> averages(List<BatteryRecord> records) {
        Average inUse = new Average("En uso");
        Average charging = new Average("Al cargar, en uso");
        Average asleep = new Average("Dormida o fuera de la app");

        Average current = null;
        for (int i = 1; i < records.size(); i++) {
            BatteryRecord from = records.get(i - 1);
            BatteryRecord to = records.get(i);
            Average next = null;
            if (isReliable(from, to)) {
                if (from.inSight) {
                    next = from.charger ? charging : inUse;
                } else if (!from.charger) {
                    next = asleep;
                }
            }
            if (current != null && current != next) {
                current.endStretch();
            }
            if (next != null) {
                next.add(to.percent - from.percent, to.sinceStartMs - from.sinceStartMs);
            }
            current = next;
        }
        if (current != null) {
            current.endStretch();
        }
        return Arrays.asList(inUse.text(), charging.text(), asleep.text());
    }

    /** Tells whether the change between two records in a row can be measured. */
    private static boolean isReliable(BatteryRecord from, BatteryRecord to) {
        long byTime = to.timeMs - from.timeMs;
        long sinceStart = to.sinceStartMs - from.sinceStartMs;
        // The clocks disagree when the time was set or the tablet restarted.
        if (byTime <= 0 || sinceStart <= 0 || Math.abs(byTime - sinceStart) > MAX_CLOCK_DIFFERENCE_MS) {
            return false;
        }
        // In sight there is a record every 15 minutes, so a longer gap means that one is missing.
        if (from.inSight && sinceStart > MAX_GAP_IN_SIGHT_MS) {
            return false;
        }
        // A full battery stays at 100 % even if its charge changes.
        return from.percent != FULL && to.percent != FULL;
    }

    /** The change per hour in one case, from the stretches that are long enough. */
    private static class Average {
        // The percentage has no decimals, so a short stretch says little.
        private static final long MIN_STRETCH_MS = 30 * MINUTE_MS;
        private static final long MIN_TOTAL_MS = 2 * HOUR_MS;

        private final String name;
        private int change;
        private long durationMs;
        private int stretchChange;
        private long stretchMs;

        Average(String name) {
            this.name = name;
        }

        void add(int percentChange, long elapsedMs) {
            stretchChange += percentChange;
            stretchMs += elapsedMs;
        }

        void endStretch() {
            if (stretchMs >= MIN_STRETCH_MS) {
                change += stretchChange;
                durationMs += stretchMs;
            }
            stretchChange = 0;
            stretchMs = 0;
        }

        String text() {
            if (durationMs < MIN_TOTAL_MS) {
                return name + ": todavía no hay datos suficientes";
            }
            long tenths = Math.round(Math.abs(change) * 10.0 * HOUR_MS / durationMs);
            if (tenths == 0) {
                return name + ": no cambia";
            }
            return name + ": " + (change > 0 ? "sube " : "baja ") + tenths / 10 + "," + tenths % 10 + " % por hora";
        }
    }
}
