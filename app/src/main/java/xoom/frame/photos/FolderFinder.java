package xoom.frame.photos;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import xoom.frame.core.FolderCount;

/** Finds the folders that have photos, for one search. It opens no file, and never logs their names. */
public class FolderFinder {
    private static final int MAX_LEVELS = 3;
    /** Where the other apps keep their files, at the root of the storage. */
    private static final String APPS_FOLDER = "Android";
    private static final List<String> EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "webp");

    private final File storage;
    /** Volatile because the search runs on another thread than the one that abandons it. */
    private volatile boolean abandoned;

    /** @param storage the root of the storage. Its own loose photos are not offered. */
    public FolderFinder(File storage) {
        this.storage = storage;
    }

    /**
     * Gives the folders with photos, sorted by path, and always the chosen one. If the search is abandoned, the list is
     * incomplete.
     *
     * @param chosen path inside the storage
     */
    public List<FolderCount> find(String chosen) {
        Map<String, Integer> photosByPath = new TreeMap<>();
        addFolders(filesIn(storage), "", 1, photosByPath);
        if (!abandoned && !photosByPath.containsKey(chosen)) {
            // It may be missing, have no photos, or be where the search doesn't look.
            photosByPath.put(chosen, countPhotos(filesIn(new File(storage, chosen))));
        }

        List<FolderCount> folders = new ArrayList<>();
        for (Map.Entry<String, Integer> folder : photosByPath.entrySet()) {
            folders.add(new FolderCount(folder.getKey(), folder.getValue()));
        }
        return folders;
    }

    /** Makes the search end before it reads the next folder. It can be called from any thread. */
    public void abandon() {
        abandoned = true;
    }

    private void addFolders(File[] files, String parentPath, int level, Map<String, Integer> photosByPath) {
        for (File file : files) {
            if (abandoned) {
                return;
            }
            String path = parentPath + file.getName();
            if (file.isHidden() || path.equals(APPS_FOLDER) || !file.isDirectory()) {
                continue;
            }
            File[] inside = filesIn(file);
            int photos = countPhotos(inside);
            if (photos > 0) {
                photosByPath.put(path, photos);
            }
            if (level < MAX_LEVELS) {
                addFolders(inside, path + "/", level + 1, photosByPath);
            }
        }
    }

    /** Empty if the folder is missing or can't be read. */
    private static File[] filesIn(File folder) {
        File[] files = folder.listFiles();
        return files == null ? new File[0] : files;
    }

    private static int countPhotos(File[] files) {
        int photos = 0;
        for (File file : files) {
            if (isPhoto(file)) {
                photos++;
            }
        }
        return photos;
    }

    private static boolean isPhoto(File file) {
        String name = file.getName();
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ENGLISH);
        // A name without a dot has no extension, even if it is "jpg".
        return name.contains(".") && EXTENSIONS.contains(extension) && !file.isHidden() && file.isFile();
    }
}
