package xoom.frame.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Shows a text or a whole photo, centered on black. It frees each photo when it stops showing it. */
public class PhotoScreen extends FrameLayout {
    private static final int TEXT_SIZE_SP = 48;

    private final TextView text;
    private final ImageView image;
    private Bitmap photo;

    public PhotoScreen(Context context) {
        super(context);
        setBackgroundColor(Color.BLACK);

        text = new TextView(context);
        text.setTextSize(TEXT_SIZE_SP);
        text.setGravity(Gravity.CENTER);
        addView(text);

        image = new ImageView(context);
        // Also enlarges the photos that are smaller than the screen.
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(image);
    }

    public void showText(CharSequence newText) {
        text.setText(newText);
        replacePhoto(null);
    }

    /** Takes over the photo: nobody else may use or recycle it. */
    public void showPhoto(Bitmap newPhoto) {
        text.setText(null);
        replacePhoto(newPhoto);
    }

    /** Leaves the screen black and frees the photo. */
    public void clear() {
        showText(null);
    }

    private void replacePhoto(Bitmap newPhoto) {
        Bitmap old = photo;
        photo = newPhoto;
        image.setImageBitmap(newPhoto);
        // After taking it out of the view, which fails if it draws a recycled bitmap.
        if (old != null) {
            old.recycle();
        }
    }
}
