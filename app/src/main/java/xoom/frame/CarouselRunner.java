package xoom.frame;

import android.graphics.Bitmap;
import android.os.AsyncTask;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import java.io.File;
import java.util.Random;
import xoom.frame.core.Carousel;
import xoom.frame.core.PhotoOrder;
import xoom.frame.photos.PhotoFolder;
import xoom.frame.ui.PhotoScreen;

/** Shows the photos of one folder, one after another, between start and stop. Only for the main thread. */
class CarouselRunner {
    private static final long PHOTO_TIME_MS = 30_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable nextSearch = this::search;
    /** Size to load the photos for. */
    private final DisplayMetrics size = new DisplayMetrics();
    private final PhotoScreen screen;
    /** As it was chosen: its path inside the storage of the tablet. */
    private final String path;
    private final PhotoFolder folder;
    private final Carousel<Bitmap> carousel;
    /** The search in progress, or null. */
    private Search search;

    CarouselRunner(PhotoScreen screen, String path) {
        this.screen = screen;
        this.path = path;
        folder = new PhotoFolder(new File(Environment.getExternalStorageDirectory(), path));
        carousel = new Carousel<>(new PhotoOrder(new Random()), loaderFor(folder, size));
    }

    /** What is shown when the folder has no photo that can be shown. */
    static String noPhotosText(String path) {
        return "No hay fotos para mostrar en " + path;
    }

    /** Looks for a new photo right away. After a stop, it goes on with the same round. */
    void start() {
        search();
    }

    /** Leaves on the screen what it was showing. */
    void stop() {
        handler.removeCallbacks(nextSearch);
        if (search != null) {
            search.abandon();
            search = null;
        }
    }

    private void search() {
        // Read every time, because it changes when the tablet is turned.
        size.setTo(screen.getResources().getDisplayMetrics());
        search = new Search(this);
        // One at a time: a search that was abandoned ends before this one starts.
        search.execute();
    }

    private void show(Carousel.Photo<Bitmap> photo) {
        search = null;
        if (photo == null) {
            screen.showText(noPhotosText(path));
        } else {
            screen.showPhoto(photo.image);
            carousel.shown(photo);
        }
        // Only now, so that a slow search never overlaps with the next one.
        handler.postDelayed(nextSearch, PHOTO_TIME_MS);
    }

    /** Static, so that a search that is still running doesn't keep a closed screen in memory. */
    private static Carousel.Loader<Bitmap> loaderFor(PhotoFolder folder, DisplayMetrics size) {
        return name -> folder.load(name, size.widthPixels, size.heightPixels);
    }

    /** Finds and loads the next photo outside the main thread. */
    private static class Search extends AsyncTask<Void, Void, Carousel.Photo<Bitmap>> {
        private final PhotoFolder folder;
        private final Carousel<Bitmap> carousel;
        /** Only used on the main thread. Null once abandoned, so its screen is never kept after a stop. */
        private CarouselRunner runner;

        Search(CarouselRunner runner) {
            this.runner = runner;
            folder = runner.folder;
            carousel = runner.carousel;
        }

        void abandon() {
            runner = null;
            cancel(false);
        }

        @Override
        protected Carousel.Photo<Bitmap> doInBackground(Void... nothing) {
            return carousel.next(folder.list());
        }

        @Override
        protected void onPostExecute(Carousel.Photo<Bitmap> photo) {
            // Android 4.0.4 also calls this one if it was cancelled when the photo was already loaded.
            if (runner == null) {
                recycle(photo);
            } else {
                runner.show(photo);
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
