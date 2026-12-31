package xoom.frame.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the next photo that can be shown, skipping the files that don't load. T is the type of a loaded photo.
 *
 * <p>It is not synchronized: next() may run on another thread than shown(), but never at the same time.
 */
public class Carousel<T> {
    /** Loads one photo. */
    public interface Loader<T> {
        /** Gives the loaded photo, or null if the file can't be shown as one. */
        T load(String name);
    }

    /** A loaded photo and the name it came from. */
    public static class Photo<T> {
        public final String name;
        public final T image;

        private Photo(String name, T image) {
            this.name = name;
            this.image = image;
        }
    }

    private final PhotoOrder order;
    private final Loader<T> loader;

    public Carousel(PhotoOrder order, Loader<T> loader) {
        this.order = order;
        this.loader = loader;
    }

    /** Loads the next photo, or gives null if none of the names loads. It tries each one once at most. */
    public Photo<T> next(List<String> names) {
        List<String> untried = new ArrayList<>(names);
        String name = order.next(untried);
        while (name != null) {
            T image = loader.load(name);
            if (image != null) {
                return new Photo<>(name, image);
            }
            // Only left out of this search: the file may still be being copied, so the next one tries it again.
            untried.remove(name);
            name = order.next(untried);
        }
        return null;
    }

    /** Records that the photo appeared on the screen. Call it once per appearance, and never if it wasn't seen. */
    public void shown(Photo<T> photo) {
        order.shown(photo.name);
    }
}
