package xoom.frame.power;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import xoom.frame.core.BatteryRecord;

/**
 * Keeps the battery records in a text file, one per line. If the file can't be read or written nothing fails, as the
 * photos matter more than a record.
 *
 * <p>It is not synchronized: use it from one thread only.
 */
public class BatteryFile {
    private final File file;

    public BatteryFile(File file) {
        this.file = file;
    }

    /** Adds a record at the end. */
    public void append(BatteryRecord record) {
        try (FileWriter writer = new FileWriter(file, true)) {
            writer.write(textOf(record));
        } catch (IOException e) {
            // This record is lost, and the next one is tried again.
        }
    }

    /** Gives the records in the order they were added, without the damaged ones. Empty if there are none. */
    public List<BatteryRecord> read() {
        try {
            return readAll();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    /** Deletes the records that are more than 30 days old. If it can't, the file stays as it was. */
    public void trim(long nowMs) {
        File trimmed = new File(file.getPath() + ".new");
        try {
            StringBuilder kept = new StringBuilder();
            boolean anyOld = false;
            // Not read(): a file that failed halfway would look like a short one, and lose the rest.
            for (BatteryRecord record : readAll()) {
                if (record.isOld(nowMs)) {
                    anyOld = true;
                } else {
                    kept.append(textOf(record));
                }
            }
            if (anyOld) {
                write(trimmed, kept.toString());
                if (!trimmed.renameTo(file)) {
                    trimmed.delete();
                }
            }
        } catch (IOException e) {
            trimmed.delete();
        }
    }

    private List<BatteryRecord> readAll() throws IOException {
        List<BatteryRecord> records = new ArrayList<>();
        if (!file.exists()) {
            return records;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                BatteryRecord record = BatteryRecord.fromLine(line);
                if (record != null) {
                    records.add(record);
                }
                line = reader.readLine();
            }
        }
        return records;
    }

    private static void write(File target, String text) throws IOException {
        try (FileOutputStream out = new FileOutputStream(target)) {
            out.write(text.getBytes("US-ASCII"));
            // On the disk before it replaces the other file, or a power cut could leave an empty one.
            out.getFD().sync();
        }
    }

    /** Starts with the line break, so that an unfinished record before it doesn't damage this one. */
    private static String textOf(BatteryRecord record) {
        return "\n" + record.toLine();
    }
}
