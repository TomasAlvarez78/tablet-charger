package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The expected sizes are worked out by hand from the shape of each photo, on the Xoom's screen without its bar. */
public class PhotoFitTest {
    private static final int SCREEN_WIDTH = 1280;
    private static final int SCREEN_HEIGHT = 752;
    private static final int TURNED_SCREEN_WIDTH = 800;
    private static final int TURNED_SCREEN_HEIGHT = 1232;

    private static final int NOT_RECORDED = 0;
    private static final int TURN_180 = 3;
    private static final int TURN_90 = 6;
    private static final int TURN_270 = 8;

    @Test
    public void fitsTheWholePhoto() {
        assertFills("Landscape", 4000, 3000, 1002.67, 752);
        assertFills("Portrait", 3000, 4000, 564, 752);
        assertFills("Panorama", 8000, 2000, 1280, 320);
        assertFills("Very long panorama", 12000, 100, 1280, 10.67);
        assertFills("Panorama thinner than a pixel", 20000, 10, 1280, 0.64);
        assertFills("Exactly the screen", 1280, 752, 1280, 752);
        assertFills("Only wider than the screen", 1600, 300, 1280, 240);
        assertFills("Only taller than the screen", 1000, 900, 835.56, 752);

        assertFillsTurnedScreen("Landscape", 4000, 3000, 800, 600);
        assertFillsTurnedScreen("Portrait", 3000, 4000, 800, 1066.67);
        assertFillsTurnedScreen("Panorama", 8000, 2000, 800, 200);
        assertFillsTurnedScreen("Tall panorama", 2000, 8000, 308, 1232);
    }

    @Test
    public void turnsAsTheCameraRecorded() {
        assertEquals(180, onScreen(4000, 3000, TURN_180).rotation);
        assertEquals(90, onScreen(4000, 3000, TURN_90).rotation);
        assertEquals(270, onScreen(4000, 3000, TURN_270).rotation);

        assertSize("Upside down", onScreen(4000, 3000, TURN_180), 4000, 3000, 1002.67, 752);
        for (int orientation : new int[] {TURN_90, TURN_270}) {
            String turn = "EXIF " + orientation + ", ";
            assertSize(turn + "portrait", onScreen(4000, 3000, orientation), 4000, 3000, 564, 752);
            assertSize(turn + "landscape", onScreen(3000, 4000, orientation), 3000, 4000, 1002.67, 752);
            assertSize(turn + "panorama", onScreen(2000, 8000, orientation), 2000, 8000, 1280, 320);
            assertSize(turn + "fits only as stored", onScreen(1000, 700, orientation), 1000, 700, 526.4, 752);
            assertSize(turn + "fits only once turned", onScreen(700, 1200, orientation), 700, 1200, 1200, 700);
        }
    }

    @Test
    public void leavesOtherPhotosAsTheyAre() {
        int upright = 1;
        int[] mirrored = {2, 4, 5, 7};
        int[] unknown = {-1, 9, 90, 1000};
        assertNotTurned(NOT_RECORDED);
        assertNotTurned(upright);
        for (int orientation : mirrored) {
            assertNotTurned(orientation);
        }
        for (int orientation : unknown) {
            assertNotTurned(orientation);
        }
    }

    @Test
    public void reducesALargePhoto() {
        // The largest power of 2 that leaves the read photo no smaller than it is seen.
        assertReduced(4000, 3000, NOT_RECORDED, 2);
        assertReduced(3000, 4000, NOT_RECORDED, 4);
        assertReduced(4000, 3000, TURN_90, 4);
        assertReduced(3000, 4000, TURN_270, 2);
        assertReduced(4000, 3000, TURN_180, 2);
        assertReduced(8000, 2000, NOT_RECORDED, 4);
        assertReduced(12000, 100, NOT_RECORDED, 8);
        assertReduced(1600, 300, NOT_RECORDED, 1);
        // Twice the screen can be halved; one pixel less cannot.
        assertReduced(2560, 1504, NOT_RECORDED, 2);
        assertReduced(2559, 1503, NOT_RECORDED, 1);
    }

    @Test
    public void keepsASmallPhotoSize() {
        assertKept(640, 480, NOT_RECORDED, 640, 480);
        assertKept(480, 640, NOT_RECORDED, 480, 640);
        assertKept(1279, 751, NOT_RECORDED, 1279, 751);
        assertKept(640, 480, TURN_180, 640, 480);
        assertKept(640, 480, TURN_90, 480, 640);
        assertKept(640, 480, TURN_270, 480, 640);
    }

    private static PhotoFit onScreen(int storedWidth, int storedHeight, int orientation) {
        return new PhotoFit(storedWidth, storedHeight, orientation, SCREEN_WIDTH, SCREEN_HEIGHT);
    }

    private static void assertFills(String photo, int storedWidth, int storedHeight, double width, double height) {
        PhotoFit fit = onScreen(storedWidth, storedHeight, NOT_RECORDED);
        assertSize(photo, fit, storedWidth, storedHeight, width, height);
        assertTouchesTwoEdges(photo, fit, SCREEN_WIDTH, SCREEN_HEIGHT);
    }

    private static void assertFillsTurnedScreen(String photo, int storedWidth, int storedHeight, double width,
            double height) {
        PhotoFit fit = new PhotoFit(storedWidth, storedHeight, NOT_RECORDED, TURNED_SCREEN_WIDTH,
                TURNED_SCREEN_HEIGHT);
        String message = photo + " on the turned screen";
        assertSize(message, fit, storedWidth, storedHeight, width, height);
        assertTouchesTwoEdges(message, fit, TURNED_SCREEN_WIDTH, TURNED_SCREEN_HEIGHT);
    }

    private static void assertTouchesTwoEdges(String photo, PhotoFit fit, int screenWidth, int screenHeight) {
        String message = photo + " is " + fit.width + " x " + fit.height;
        assertTrue(message, fit.width <= screenWidth && fit.height <= screenHeight);
        assertTrue(message, fit.width == screenWidth || fit.height == screenHeight);
    }

    /** Up to one pixel away from the exact size, which may not be whole, and the scales lead to it. */
    private static void assertSize(String photo, PhotoFit fit, int storedWidth, int storedHeight, double width,
            double height) {
        assertEquals(photo + ", width", width, fit.width, 1);
        assertEquals(photo + ", height", height, fit.height, 1);
        assertTrue(photo + " has no size", fit.width > 0 && fit.height > 0);

        // Android may round the reduced size either way.
        int sample = fit.sampleSize;
        assertScalesGiveTheSize(photo, fit, Math.max(1, storedWidth / sample), Math.max(1, storedHeight / sample));
        assertScalesGiveTheSize(photo, fit, roundUp(storedWidth, sample), roundUp(storedHeight, sample));
    }

    /** Scales what was read, and then turns it: a quarter turn swaps its sides. */
    private static void assertScalesGiveTheSize(String photo, PhotoFit fit, int readWidth, int readHeight) {
        String message = photo + " read at " + readWidth + " x " + readHeight;
        float scaledWidth = readWidth * fit.scaleX(readWidth);
        float scaledHeight = readHeight * fit.scaleY(readHeight);
        boolean quarterTurn = fit.rotation % 180 != 0;
        assertEquals(message, fit.width, quarterTurn ? scaledHeight : scaledWidth, 0.01);
        assertEquals(message, fit.height, quarterTurn ? scaledWidth : scaledHeight, 0.01);
    }

    private static void assertNotTurned(int orientation) {
        PhotoFit fit = onScreen(4000, 3000, orientation);
        assertEquals("EXIF " + orientation, 0, fit.rotation);
        assertSize("EXIF " + orientation, fit, 4000, 3000, 1002.67, 752);
    }

    private static void assertReduced(int storedWidth, int storedHeight, int orientation, int sampleSize) {
        PhotoFit fit = onScreen(storedWidth, storedHeight, orientation);
        String photo = storedWidth + " x " + storedHeight + ", EXIF " + orientation;
        assertEquals(photo, sampleSize, fit.sampleSize);
        assertTouchesTwoEdges(photo, fit, SCREEN_WIDTH, SCREEN_HEIGHT);

        long read = (long) roundUp(storedWidth, sampleSize) * roundUp(storedHeight, sampleSize);
        long seen = (long) fit.width * fit.height;
        assertTrue(photo + " reads " + read + " points to show " + seen, read < 4 * seen);
    }

    private static void assertKept(int storedWidth, int storedHeight, int orientation, int width, int height) {
        PhotoFit fit = onScreen(storedWidth, storedHeight, orientation);
        String photo = storedWidth + " x " + storedHeight + ", EXIF " + orientation;
        assertEquals(photo, 1, fit.sampleSize);
        assertEquals(photo, width, fit.width);
        assertEquals(photo, height, fit.height);
        assertEquals(photo, 1, fit.scaleX(storedWidth), 0);
        assertEquals(photo, 1, fit.scaleY(storedHeight), 0);
    }

    private static int roundUp(int side, int divisor) {
        return (side + divisor - 1) / divisor;
    }
}
