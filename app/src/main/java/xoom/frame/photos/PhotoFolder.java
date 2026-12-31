package xoom.frame.photos;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import xoom.frame.core.PhotoFit;

/** Lists and loads the photos of one folder. It only reads them, and never logs their names. */
public class PhotoFolder {
    private final File folder;

    public PhotoFolder(File folder) {
        this.folder = folder;
    }

    /** Names of the files that are directly in the folder, photos or not. Empty if it can't be read. */
    public List<String> list() {
        List<String> names = new ArrayList<>();
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    names.add(file.getName());
                }
            }
        }
        return names;
    }

    /** Loads a file upright and no larger than the screen, or gives null if it can't be shown as a photo. */
    public Bitmap load(String name, int screenWidth, int screenHeight) {
        try {
            ParcelFileDescriptor file =
                    ParcelFileDescriptor.open(new File(folder, name), ParcelFileDescriptor.MODE_READ_ONLY);
            // Not try-with-resources: this class is not Closeable until API 16.
            try {
                return load(file, screenWidth, screenHeight);
            } finally {
                file.close();
            }
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            // Not logged: the message may have the name of the photo.
            return null;
        }
    }

    private static Bitmap load(ParcelFileDescriptor file, int screenWidth, int screenHeight) {
        FileDescriptor descriptor = file.getFileDescriptor();
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        // Leaves the position as it was, so the same descriptor can be read again below.
        BitmapFactory.decodeFileDescriptor(descriptor, null, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }

        int orientation = "image/jpeg".equals(options.outMimeType) ? orientationOf(file) : 0;
        PhotoFit fit = new PhotoFit(options.outWidth, options.outHeight, orientation, screenWidth, screenHeight);
        options.inJustDecodeBounds = false;
        options.inSampleSize = fit.sampleSize;
        Bitmap read = BitmapFactory.decodeFileDescriptor(descriptor, null, options);
        return read == null ? null : turnAndReduce(read, fit);
    }

    /** The EXIF value, or 0 if there is none or it can't be read: the photo is then shown as it is stored. */
    private static int orientationOf(ParcelFileDescriptor file) {
        // Android 4.0.4 logs the path that it can't open, so it gets one without the name of the photo.
        // By thread and not /proc/self, which old kernels may deny outside the main thread.
        String path = "/proc/" + Process.myTid() + "/fd/" + file.getFd();
        try {
            return new ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0);
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** Recycles the bitmap it receives, unless it is also the one it gives. */
    private static Bitmap turnAndReduce(Bitmap read, PhotoFit fit) {
        Bitmap ready = null;
        try {
            Matrix matrix = new Matrix();
            matrix.setScale(fit.scaleX(read.getWidth()), fit.scaleY(read.getHeight()));
            matrix.postRotate(fit.rotation);
            // Gives the same bitmap when there is nothing to change.
            ready = Bitmap.createBitmap(read, 0, 0, read.getWidth(), read.getHeight(), matrix, true);
            return ready;
        } finally {
            if (ready != read) {
                read.recycle();
            }
        }
    }
}
