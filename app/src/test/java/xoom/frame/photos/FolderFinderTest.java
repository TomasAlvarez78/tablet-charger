package xoom.frame.photos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import xoom.frame.core.FolderCount;

/** Uses temporary folders with invented files. */
public class FolderFinderTest {
    // Any fixed date in the past, so that a write while searching would show.
    private static final long OLD_DATE = 1000000000000L;
    private static final String CHOSEN = "DCIM/MarcoFotos";

    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private File storage;

    @Before
    public void createStorage() throws IOException {
        storage = temporary.newFolder("storage");
    }

    @Test
    public void findsFoldersWithPhotosUpToThreeLevels() throws IOException {
        write("Viajes/a.jpg");
        write("Viajes/Mar/b.jpg");
        write("Viajes/Mar/Enero/c.jpg");
        write("Viajes/Mar/Enero/Cuatro/d.jpg");
        write(CHOSEN + "/e.jpg");
        // The folders above this one have no photos of their own.
        write("Bluetooth/Recibidos/Casa/f.jpg");
        write("Textos/notes.txt");
        write(".oculta/g.jpg");
        write(".oculta/Dentro/h.jpg");
        write("Viajes/.oculta/i.jpg");
        write("Android/j.jpg");
        write("Android/data/k.jpg");
        // What is loose in the storage is not offered.
        write("loose.jpg");

        assertFinds(CHOSEN, "Bluetooth/Recibidos/Casa: 1", "DCIM/MarcoFotos: 1", "Viajes: 1", "Viajes/Mar: 1",
                "Viajes/Mar/Enero: 1");
    }

    @Test
    public void countsOnlyLoosePhotos() throws IOException {
        for (String extension : Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "webp", "JPG", "JPEG", "PNG", "GIF",
                "BMP", "WEBP", "Jpg")) {
            // The disk of the computer may not tell uppercase from lowercase, so the names differ in more than that.
            write(CHOSEN + "/" + extension.hashCode() + "." + extension);
        }
        write(CHOSEN + "/notes.txt");
        write(CHOSEN + "/video.mp4");
        write(CHOSEN + "/scan.tiff");
        write(CHOSEN + "/beach.jpg.txt");
        write(CHOSEN + "/jpg");
        write(CHOSEN + "/.hidden.jpg");
        // A folder is not a photo, even with the name of one.
        write(CHOSEN + "/trip.jpg/one.jpg");
        write(CHOSEN + "/trip.jpg/two.png");

        assertFinds(CHOSEN, "DCIM/MarcoFotos: 13", "DCIM/MarcoFotos/trip.jpg: 2");
    }

    @Test
    public void alwaysListsTheChosenFolder() throws IOException {
        assertFinds(CHOSEN, "DCIM/MarcoFotos: 0");

        write("Bluetooth/a.jpg");
        write("Viajes/b.jpg");
        assertFinds(CHOSEN, "Bluetooth: 1", "DCIM/MarcoFotos: 0", "Viajes: 1");

        assertTrue(new File(storage, CHOSEN).mkdirs());
        assertFinds(CHOSEN, "Bluetooth: 1", "DCIM/MarcoFotos: 0", "Viajes: 1");

        write(CHOSEN + "/notes.txt");
        assertFinds(CHOSEN, "Bluetooth: 1", "DCIM/MarcoFotos: 0", "Viajes: 1");

        // With photos it is there once, like any other.
        write(CHOSEN + "/c.jpg");
        assertFinds(CHOSEN, "Bluetooth: 1", "DCIM/MarcoFotos: 1", "Viajes: 1");

        // Without the storage too.
        assertEquals(Arrays.asList("DCIM/MarcoFotos: 0"),
                textsOf(new FolderFinder(new File(storage, "missing")).find(CHOSEN)));
    }

    @Test
    public void changesNothing() throws IOException {
        write("Viajes/a.jpg");
        write("Viajes/Mar/Enero/b.PNG");
        write("Textos/notes.txt");
        write(".oculta/c.jpg");
        write("Android/data/d.jpg");
        assertTrue(new File(storage, "Vacia").mkdir());
        setOldDates(storage);
        Map<String, String> before = new TreeMap<>();
        describe(storage, before);
        assertTrue("The dates were not set", before.get(storage.getPath()).startsWith(OLD_DATE + " "));

        // The first one has photos, and the last one doesn't exist.
        for (String chosen : Arrays.asList("Viajes", "Vacia", CHOSEN)) {
            new FolderFinder(storage).find(chosen);
            Map<String, String> after = new TreeMap<>();
            describe(storage, after);
            assertEquals("Searching changed the storage", before, after);
        }
    }

    @Test
    public void stopsBeforeTheNextFolderWhenAbandoned() throws IOException {
        for (String folder : Arrays.asList("A", "A/Dentro", "B", "C", CHOSEN)) {
            write(folder + "/photo.jpg");
        }
        List<String> read = new ArrayList<>();
        FolderFinder[] finder = new FolderFinder[1];
        // Abandons the search while it reads the first folder inside the storage.
        finder[0] = new FolderFinder(new WatchedFile(storage, folder -> {
            if (!folder.equals(storage.getPath())) {
                read.add(folder);
                finder[0].abandon();
            }
        }));

        List<FolderCount> found = finder[0].find(CHOSEN);

        assertEquals("Folders read: " + read, 1, read.size());
        assertTrue("Found " + textsOf(found), found.size() <= 1);
    }

    private void assertFinds(String chosen, String... expected) {
        assertEquals(Arrays.asList(expected), textsOf(new FolderFinder(storage).find(chosen)));
    }

    /** Like "DCIM/MarcoFotos: 3", in the order of the list. */
    private static List<String> textsOf(List<FolderCount> folders) {
        List<String> texts = new ArrayList<>();
        for (FolderCount folder : folders) {
            texts.add(folder.path + ": " + folder.photos);
        }
        return texts;
    }

    /** Creates a file, and the folders above it. */
    private void write(String path) throws IOException {
        File file = new File(storage, path);
        Files.createDirectories(file.getParentFile().toPath());
        Files.write(file.toPath(), ("Invented content of " + path).getBytes(StandardCharsets.UTF_8));
    }

    /** The folders go after what they have inside. */
    private static void setOldDates(File file) {
        if (file.isDirectory()) {
            for (File inside : file.listFiles()) {
                setOldDates(inside);
            }
        }
        assertTrue(file.setLastModified(OLD_DATE));
    }

    /** Adds the date and the content of a file or folder, and of everything inside, by path. */
    private static void describe(File file, Map<String, String> descriptions) throws IOException {
        String content = "folder";
        if (file.isDirectory()) {
            for (File inside : file.listFiles()) {
                describe(inside, descriptions);
            }
        } else {
            content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        }
        descriptions.put(file.getPath(), file.lastModified() + " " + content);
    }

    private interface Watcher {
        void onRead(String folder);
    }

    /** A real file that says when it is listed, and so does everything inside. */
    private static class WatchedFile extends File {
        private final transient Watcher watcher;

        WatchedFile(File file, Watcher watcher) {
            super(file.getPath());
            this.watcher = watcher;
        }

        @Override
        public File[] listFiles() {
            File[] files = super.listFiles();
            if (files == null) {
                return null;
            }
            watcher.onRead(getPath());
            for (int i = 0; i < files.length; i++) {
                files[i] = new WatchedFile(files[i], watcher);
            }
            return files;
        }
    }
}
