package xoom.frame.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FolderCountTest {
    @Test
    public void saysHowManyPhotos() {
        assertReads("0 fotos", 0);
        assertReads("1 foto", 1);
        assertReads("12 fotos", 12);
    }

    private static void assertReads(String expected, int photos) {
        FolderCount folder = new FolderCount("Pictures/Viajes", photos);
        assertEquals(expected, folder.photosText());
        assertEquals("Pictures/Viajes", folder.path);
    }
}
