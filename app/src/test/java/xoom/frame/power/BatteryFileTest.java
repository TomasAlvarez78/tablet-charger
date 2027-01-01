package xoom.frame.power;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import xoom.frame.core.BatteryRecord;

/** Uses a temporary folder and invented records, with a fixed date as today. */
public class BatteryFileTest {
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long TODAY = 1798823700000L;

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private final BatteryRecord first = new BatteryRecord(TODAY, 5400000L, 78, true, false, 312, 4050);
    private final BatteryRecord second = new BatteryRecord(TODAY + 900000L, 6300000L, 77, false, true, 298, 3990);
    private final BatteryRecord third = new BatteryRecord(TODAY + 1800000L, 7200000L, 76, false, true, 301, 3980);

    private File file;
    private BatteryFile battery;

    @Before
    public void useAnEmptyFolder() {
        file = new File(temporary.getRoot(), "battery.txt");
        battery = new BatteryFile(file);
    }

    @Test
    public void keepsTheRecordsInOrder() {
        battery.append(first);
        battery.append(second);

        assertReads(battery, first, second);
        // Another one over the same file, as when the app opens again.
        assertReads(new BatteryFile(file), first, second);
    }

    @Test
    public void startsEmpty() throws IOException {
        assertReads(battery);
        battery.trim(TODAY);
        assertReads(battery);

        assertTrue(file.createNewFile());
        assertReads(battery);
    }

    @Test
    public void skipsDamagedRecords() throws IOException {
        // The format that design.md gives, with the damaged ones between healthy ones.
        write("\n" + first.toLine()
                + "\nthis is not a record"
                + "\n" + second.toLine()
                + "\n1798825000000;6500000;150;0;1;300;3985;"
                + "\n1798825100000;6600000;77;0;1;300;39"
                + "\n" + third.toLine());

        assertReads(battery, first, second, third);
    }

    @Test
    public void survivesAnUnfinishedRecord() throws IOException {
        battery.append(first);
        int healthy = (int) file.length();
        battery.append(second);
        byte[] whole = Files.readAllBytes(file.toPath());

        // The second one cut at every place, from nothing written to only its last character missing.
        for (int length = healthy; length < whole.length; length++) {
            Files.write(file.toPath(), Arrays.copyOf(whole, length));
            battery.append(third);
            assertReads(battery, first, third);
        }
    }

    @Test
    public void dropsRecordsOlderThanThirtyDays() throws IOException {
        File neighbor = temporary.newFile("other.txt");
        Files.write(neighbor.toPath(), "Invented content".getBytes(StandardCharsets.UTF_8));
        BatteryRecord old = recordedAt(TODAY - 31 * DAY);
        // Exactly 30 days isn't more than 30 days.
        BatteryRecord limit = recordedAt(TODAY - 30 * DAY);
        BatteryRecord recent = recordedAt(TODAY - 29 * DAY);
        battery.append(old);
        battery.append(limit);
        battery.append(recent);
        battery.append(first);

        battery.trim(TODAY);

        assertReads(battery, limit, recent, first);
        assertEquals("Invented content", new String(Files.readAllBytes(neighbor.toPath()), StandardCharsets.UTF_8));
        String[] names = temporary.getRoot().list();
        Arrays.sort(names);
        assertArrayEquals(new String[] {"battery.txt", "other.txt"}, names);

        battery.append(second);
        assertReads(battery, limit, recent, first, second);
    }

    @Test
    public void keepsRecordsWhenTheDateGoesBack() {
        battery.append(first);
        battery.append(second);

        battery.trim(TODAY - 365 * DAY);

        assertReads(battery, first, second);
    }

    private static BatteryRecord recordedAt(long timeMs) {
        return new BatteryRecord(timeMs, 5400000L, 50, false, true, 300, 3900);
    }

    private void write(String text) throws IOException {
        Files.write(file.toPath(), text.getBytes(StandardCharsets.US_ASCII));
    }

    private static void assertReads(BatteryFile battery, BatteryRecord... expected) {
        assertEquals(describe(Arrays.asList(expected)), describe(battery.read()));
    }

    /** Every value of each record, as they can't be compared. */
    private static List<String> describe(List<BatteryRecord> records) {
        List<String> texts = new ArrayList<>();
        for (BatteryRecord record : records) {
            texts.add(record.timeMs + " ms, " + record.sinceStartMs + " ms since start, " + record.percent + " %, charger "
                    + record.charger + ", in sight " + record.inSight + ", " + record.tenthsOfDegree + " tenths, "
                    + record.millivolts + " mV");
        }
        return texts;
    }
}
