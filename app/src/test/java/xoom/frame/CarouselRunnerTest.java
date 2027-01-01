package xoom.frame;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Checks what the carousel says when it has no photo to show. */
public class CarouselRunnerTest {
    @Test
    public void namesTheChosenFolder() {
        assertEquals("No hay fotos para mostrar en Pictures/Viajes", CarouselRunner.noPhotosText("Pictures/Viajes"));
    }
}
