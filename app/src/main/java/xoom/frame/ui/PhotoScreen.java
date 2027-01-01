package xoom.frame.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import xoom.frame.R;

/**
 * Shows a text or a whole photo, centered on black, and a gear for a while after each touch. It frees each photo when it stops
 * showing it.
 */
public class PhotoScreen extends FrameLayout {
    private static final int TEXT_SIZE_SP = 48;
    private static final int GEAR_MARGIN_DP = 16;
    private static final long GEAR_TIME_MS = 5_000;

    private final TextView text;
    private final ImageView image;
    private final ImageView gear;
    private final Runnable hideGear = this::hideGear;
    private Bitmap photo;

    /** Runs onGear after each touch on the gear. */
    public PhotoScreen(Context context, Runnable onGear) {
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

        gear = new ImageView(context);
        gear.setImageResource(R.drawable.gear);
        gear.setOnClickListener(view -> onGear.run());
        // At the top, as Android has its bar at the bottom.
        LayoutParams corner =
                new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.RIGHT);
        int margin = Math.round(GEAR_MARGIN_DP * getResources().getDisplayMetrics().density);
        corner.setMargins(margin, margin, margin, margin);
        addView(gear, corner);
        hideGear();
    }

    /** Sees every touch, also those on the gear. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        // First, so that the touch that brings the gear up is never a touch on the gear.
        super.dispatchTouchEvent(event);
        showGear();
        // Without this, Android would not send the rest of the touch.
        return true;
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

    private void showGear() {
        gear.setVisibility(VISIBLE);
        removeCallbacks(hideGear);
        postDelayed(hideGear, GEAR_TIME_MS);
    }

    private void hideGear() {
        gear.setVisibility(INVISIBLE);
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
