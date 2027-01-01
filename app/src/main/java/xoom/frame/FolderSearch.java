package xoom.frame;

import android.os.AsyncTask;
import android.os.Environment;
import java.util.List;
import xoom.frame.core.FolderCount;
import xoom.frame.photos.FolderFinder;
import xoom.frame.ui.SettingsScreen;

/** Finds the folders with photos outside the main thread, and shows them on the settings. For one search. */
class FolderSearch extends AsyncTask<Void, Void, List<FolderCount>> {
    private final FolderFinder finder = new FolderFinder(Environment.getExternalStorageDirectory());
    private final String chosen;
    /** Only used on the main thread. Null once abandoned, so that closed settings are never kept in memory. */
    private SettingsScreen settings;

    /** @param chosen path inside the storage of the folder in use */
    FolderSearch(SettingsScreen settings, String chosen) {
        this.settings = settings;
        this.chosen = chosen;
    }

    void abandon() {
        settings = null;
        finder.abandon();
        cancel(false);
    }

    @Override
    protected List<FolderCount> doInBackground(Void... nothing) {
        return finder.find(chosen);
    }

    @Override
    protected void onPostExecute(List<FolderCount> folders) {
        // Android 4.0.4 also calls this one if it was cancelled when the search had already ended.
        if (settings != null) {
            settings.showFolders(folders);
        }
    }
}
