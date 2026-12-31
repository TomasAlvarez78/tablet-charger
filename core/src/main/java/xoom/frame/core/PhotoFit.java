package xoom.frame.core;

/** How to load a photo so that it is upright, whole and no larger in memory than the screen. */
public class PhotoFit {
    /** How many times smaller to read the photo: a power of 2, as Android rounds any other value to one. */
    public final int sampleSize;

    /** Clockwise degrees to turn the photo by. */
    public final int rotation;

    /** Size of the loaded photo, already turned. */
    public final int width;
    public final int height;

    /** The stored size is the one before turning. The orientation is the EXIF value, or 0 if there is none. */
    public PhotoFit(int storedWidth, int storedHeight, int orientation, int screenWidth, int screenHeight) {
        rotation = rotationOf(orientation);
        int turnedWidth = isSideways() ? storedHeight : storedWidth;
        int turnedHeight = isSideways() ? storedWidth : storedHeight;

        if (turnedWidth <= screenWidth && turnedHeight <= screenHeight) {
            // The view enlarges it when drawing, which takes no memory.
            width = turnedWidth;
            height = turnedHeight;
            sampleSize = 1;
        } else if ((long) turnedWidth * screenHeight >= (long) turnedHeight * screenWidth) {
            width = screenWidth;
            height = scaleRoundingUp(turnedHeight, screenWidth, turnedWidth);
            sampleSize = sampleSizeFor(turnedWidth, screenWidth);
        } else {
            width = scaleRoundingUp(turnedWidth, screenHeight, turnedHeight);
            height = screenHeight;
            sampleSize = sampleSizeFor(turnedHeight, screenHeight);
        }
    }

    /** Horizontal scale to apply before turning. Takes the width really read, as Android rounds it its own way. */
    public float scaleX(int readWidth) {
        return (float) (isSideways() ? height : width) / readWidth;
    }

    /** Vertical scale to apply before turning, from the height really read. */
    public float scaleY(int readHeight) {
        return (float) (isSideways() ? width : height) / readHeight;
    }

    private boolean isSideways() {
        return rotation == 90 || rotation == 270;
    }

    private static int rotationOf(int orientation) {
        switch (orientation) {
            case 3:
                return 180;
            case 6:
                return 90;
            case 8:
                return 270;
            default:
                // Not recorded, unknown or mirrored: cameras only record turns.
                return 0;
        }
    }

    /** Rounds up, so that the short side of a very long photo is never 0. */
    private static int scaleRoundingUp(int side, int numerator, int denominator) {
        return (int) (((long) side * numerator + denominator - 1) / denominator);
    }

    /** Looks only at the side that fills the screen: rounding the other could rule out a good reduction. */
    private static int sampleSizeFor(int side, int target) {
        int sampleSize = 1;
        while (side / (sampleSize * 2) >= target) {
            sampleSize *= 2;
        }
        return sampleSize;
    }
}
