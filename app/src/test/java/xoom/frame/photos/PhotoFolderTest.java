package xoom.frame.photos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Uses temporary folders with invented files. Loading images needs Android, so it is checked on the tablet. */
public class PhotoFolderTest {
    // Any fixed date in the past, so that a write while listing would show.
    private static final long OLD_DATE = 1000000000000L;

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void listsOnlyTheFilesOfTheFolder() throws IOException {
        File root = temporary.newFolder("photos");
        write(new File(root, "beach.jpg"));
        write(new File(root, "CITY.JPG"));
        // The folder isn't filtered by extension: what isn't a photo is skipped when it doesn't load.
        write(new File(root, "no extension"));
        write(new File(root, "notes.txt"));
        write(new File(temporary.getRoot(), "outside.jpg"));
        // Its name looks like a photo, and one of its files is named like one of the folder.
        File subfolder = new File(root, "trip.jpg");
        assertTrue(subfolder.mkdir());
        write(new File(subfolder, "inside.jpg"));
        write(new File(subfolder, "beach.jpg"));

        PhotoFolder photos = new PhotoFolder(root);
        Map<String, String> before = contentsOf(temporary.getRoot());
        assertLists(photos, "beach.jpg", "CITY.JPG", "no extension", "notes.txt");
        assertEquals("Listing changed the folder", before, contentsOf(temporary.getRoot()));

        write(new File(root, "added.jpg"));
        assertLists(photos, "added.jpg", "beach.jpg", "CITY.JPG", "no extension", "notes.txt");

        Files.delete(new File(root, "beach.jpg").toPath());
        assertLists(photos, "added.jpg", "CITY.JPG", "no extension", "notes.txt");
    }

    @Test
    public void givesNoFilesWithoutAReadableFolder() throws IOException {
        File root = new File(temporary.getRoot(), "photos");
        PhotoFolder photos = new PhotoFolder(root);
        assertLists(photos);

        assertTrue(root.mkdir());
        assertLists(photos);

        File onlyFile = temporary.newFile("file.jpg");
        assertLists(new PhotoFolder(onlyFile));

        write(new File(root, "beach.jpg"));
        assertLists(photos, "beach.jpg");
        try {
            // Some users, like root, can read it anyway, and then there is nothing to check.
            if (root.setReadable(false, false) && !Files.isReadable(root.toPath())) {
                assertLists(photos);
            }
        } finally {
            root.setReadable(true, true);
        }
        // The storage is available again.
        assertLists(photos, "beach.jpg");
    }

    /** In any order, and without repeated names. */
    private static void assertLists(PhotoFolder photos, String... expected) {
        List<String> names = new ArrayList<>(photos.list());
        Collections.sort(names);
        List<String> sorted = new ArrayList<>(Arrays.asList(expected));
        Collections.sort(sorted);
        assertEquals(sorted, names);
    }

    private static void write(File file) throws IOException {
        Files.write(file.toPath(), ("Invented content of " + file.getName()).getBytes(StandardCharsets.UTF_8));
        assertTrue(file.setLastModified(OLD_DATE));
    }

    /** Path, date and content of everything under a folder. */
    private static Map<String, String> contentsOf(File folder) throws IOException {
        Map<String, String> contents = new TreeMap<>();
        File[] files = folder.listFiles();
        assertTrue("Can't read the test folder", files != null);
        for (File file : files) {
            String content = "";
            if (file.isDirectory()) {
                contents.putAll(contentsOf(file));
            } else {
                content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            }
            contents.put(file.getPath(), file.lastModified() + " " + content);
        }
        return contents;
    }
}
