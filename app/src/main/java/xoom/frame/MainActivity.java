package xoom.frame;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Bitmap;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;
import java.io.File;
import java.util.Random;
import xoom.frame.core.Carousel;
import xoom.frame.core.PhotoOrder;
import xoom.frame.photos.PhotoFolder;
import xoom.frame.ui.PhotoScreen;

/** Runs the carousel while the app is in sight. It shows the name of the app until the first search ends. */
public class MainActivity extends Activity {
    private static final String FOLDER = "MarcoFotos";
    private static final String NO_PHOTOS = "No hay fotos para mostrar en DCIM/" + FOLDER;
    private static final long PHOTO_TIME_MS = 30_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable nextSearch = this::search;
    /** Size to load the photos for. */
    private final DisplayMetrics size = new DisplayMetrics();
    private PhotoFolder folder;
    private Carousel<Bitmap> carousel;
    private PhotoScreen screen;
    /** The search in progress, or null. */
    private Search search;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        File dcim = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM);
        folder = new PhotoFolder(new File(dcim, FOLDER));
        carousel = new Carousel<>(new PhotoOrder(new Random()), loaderFor(folder, size));
        screen = new PhotoScreen(this);
        // The title is the app label, from the manifest.
        screen.showText(getTitle());
        setContentView(screen);
    }

    @Override
    protected void onStart() {
        super.onStart();
        search();
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(nextSearch);
        if (search != null) {
            search.abandon();
            search = null;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        screen.clear();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Android may bring the bar back while the app is away, so ask again every time.
            // Android 4.0 may not hide it on tablets: LOW_PROFILE dims it in that case.
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LOW_PROFILE);
        }
    }

    private void search() {
        // Read every time, because it changes when the tablet is turned.
        size.setTo(getResources().getDisplayMetrics());
        search = new Search(this);
        // One at a time: a search that was abandoned ends before this one starts.
        search.execute();
    }

    private void show(Carousel.Photo<Bitmap> photo) {
        search = null;
        if (photo == null) {
            screen.showText(NO_PHOTOS);
        } else {
            screen.showPhoto(photo.image);
            carousel.shown(photo);
        }
        // Only now, so that a slow search never overlaps with the next one.
        handler.postDelayed(nextSearch, PHOTO_TIME_MS);
    }

    /** Static, so that a search that is still running doesn't keep a closed activity in memory. */
    private static Carousel.Loader<Bitmap> loaderFor(PhotoFolder folder, DisplayMetrics size) {
        return name -> folder.load(name, size.widthPixels, size.heightPixels);
    }

    /** Finds and loads the next photo outside the main thread. */
    private static class Search extends AsyncTask<Void, Void, Carousel.Photo<Bitmap>> {
        private final PhotoFolder folder;
        private final Carousel<Bitmap> carousel;
        /** Only used on the main thread. Null once abandoned, so it is never kept after onStop. */
        @SuppressLint("StaticFieldLeak")
        private MainActivity activity;

        Search(MainActivity activity) {
            this.activity = activity;
            folder = activity.folder;
            carousel = activity.carousel;
        }

        void abandon() {
            activity = null;
            cancel(false);
        }

        @Override
        protected Carousel.Photo<Bitmap> doInBackground(Void... nothing) {
            return carousel.next(folder.list());
        }

        @Override
        protected void onPostExecute(Carousel.Photo<Bitmap> photo) {
            // Android 4.0.4 also calls this one if it was cancelled when the photo was already loaded.
            if (activity == null) {
                recycle(photo);
            } else {
                activity.show(photo);
            }
        }

        @Override
        protected void onCancelled(Carousel.Photo<Bitmap> photo) {
            recycle(photo);
        }

        /** Frees a photo that nobody saw. It is null if none was loaded. */
        private static void recycle(Carousel.Photo<Bitmap> photo) {
            if (photo != null) {
                photo.image.recycle();
            }
        }
    }
}
