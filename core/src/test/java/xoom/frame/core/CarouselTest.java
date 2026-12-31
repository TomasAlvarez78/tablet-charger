package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

/** Uses simulated photos and many seeds, so that no test passes by luck or fails at random. */
public class CarouselTest {
    private static final int SEEDS = 200;
    private static final List<String> GOOD = Arrays.asList("a.jpg", "b.jpg", "c.jpg", "d.jpg", "e.jpg");
    private static final List<String> BAD = Arrays.asList("broken.jpg", "empty.jpg", "notes.txt");
    private static final List<String> ALL = join(GOOD, BAD);

    @Test
    public void skipsWhatDoesNotLoad() {
        int skipped = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            FakeLoader loader = new FakeLoader(BAD);
            Carousel.Photo<String> photo = carousel(seed, loader).next(ALL);

            String message = "Seed " + seed + ", asked for " + loader.asked;
            assertNotNull(message, photo);
            assertTrue(message, GOOD.contains(photo.name));
            assertEquals(message, imageOf(photo.name), photo.image);
            assertNoneAskedTwice(message, loader.asked);
            // Everything before the photo failed, and nothing was loaded after it.
            int last = loader.asked.size() - 1;
            assertEquals(message, photo.name, loader.asked.get(last));
            assertTrue(message, BAD.containsAll(loader.asked.subList(0, last)));
            skipped += last;
        }
        assertTrue("No seed came across a bad file", skipped > 0);
    }

    @Test
    public void givesNothingWhenNoPhotoLoads() {
        for (int seed = 0; seed < SEEDS; seed++) {
            FakeLoader loader = new FakeLoader(BAD);
            Carousel<String> carousel = carousel(seed, loader);
            for (int search = 1; search <= 3; search++) {
                loader.asked.clear();
                String message = "Seed " + seed + ", search " + search;
                assertNull(message, carousel.next(BAD));
                assertSameNames(message, BAD, loader.asked);
            }
        }
    }

    @Test
    public void showsAPhotoWhenThereIsOneAgain() {
        for (int seed = 0; seed < SEEDS; seed++) {
            FakeLoader loader = new FakeLoader(BAD);
            Carousel<String> carousel = carousel(seed, loader);

            // A photo arrives next to the bad files.
            assertNull("Seed " + seed, carousel.next(BAD));
            assertPhoto("Seed " + seed, "a.jpg", carousel.next(join(BAD, Arrays.asList("a.jpg"))));

            // One of the files that failed can be opened now.
            assertNull("Seed " + seed, carousel.next(BAD));
            loader.bad.remove("broken.jpg");
            assertPhoto("Seed " + seed, "broken.jpg", carousel.next(BAD));
        }
    }

    @Test
    public void showsTheSamePhotoWhenTheFolderComesBack() {
        FakeLoader loader = new FakeLoader(BAD);
        Carousel<String> carousel = carousel(1, loader);
        List<String> only = Arrays.asList("a.jpg");
        carousel.shown(carousel.next(only));
        assertNull(carousel.next(Collections.<String>emptyList()));
        assertPhoto("Already seen, but the only one", "a.jpg", carousel.next(only));
    }

    @Test
    public void givesNothingWithoutFiles() {
        FakeLoader loader = new FakeLoader(BAD);
        assertNull(carousel(1, loader).next(Collections.<String>emptyList()));
        assertEquals(Collections.<String>emptyList(), loader.asked);
    }

    @Test
    public void badFilesDoNotBreakTheRounds() {
        for (int seed = 0; seed < SEEDS; seed++) {
            FakeLoader loader = new FakeLoader(BAD);
            Carousel<String> carousel = carousel(seed, loader);
            String last = null;
            for (int round = 1; round <= 3; round++) {
                List<String> shown = show(carousel, loader, ALL, GOOD.size());
                String message = "Seed " + seed + ", round " + round;
                assertSameNames(message, GOOD, shown);
                assertNotEquals(message, last, shown.get(0));
                last = shown.get(shown.size() - 1);
            }
        }
    }

    @Test
    public void triesAFailedFileAgainInTheNextChange() {
        List<String> files = join(GOOD, Arrays.asList("copying.jpg"));
        int failedBefore = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            for (int before = 1; before < GOOD.size(); before++) {
                FakeLoader loader = new FakeLoader(Arrays.asList("copying.jpg"));
                Carousel<String> carousel = carousel(seed, loader);
                List<String> round = new ArrayList<>();
                for (int i = 0; i < before; i++) {
                    round.addAll(show(carousel, loader, files, 1));
                    failedBefore += loader.asked.contains("copying.jpg") ? 1 : 0;
                }
                // The copy is complete, so the photo enters the round that is under way.
                loader.bad.clear();
                round.addAll(show(carousel, loader, files, files.size() - before));
                assertSameNames("Seed " + seed + ", complete after " + before, files, round);
            }
        }
        assertTrue("The file was never tried while it was incomplete", failedBefore > 0);
    }

    @Test
    public void aPhotoThatWasNotShownStaysPending() {
        for (int seed = 0; seed < SEEDS; seed++) {
            FakeLoader loader = new FakeLoader(BAD);
            Carousel<String> carousel = carousel(seed, loader);
            List<String> round = show(carousel, loader, ALL, 2);
            // Loaded, but the app closes before it is seen.
            Carousel.Photo<String> unseen = carousel.next(ALL);
            assertFalse("Seed " + seed, round.contains(unseen.name));
            round.addAll(show(carousel, loader, ALL, GOOD.size() - 2));
            assertSameNames("Seed " + seed + ", not shown: " + unseen.name, GOOD, round);
        }
    }

    @Test
    public void doesNotChangeTheReceivedList() {
        for (int seed = 0; seed < SEEDS; seed++) {
            Carousel<String> carousel = carousel(seed, new FakeLoader(BAD));
            List<String> all = new ArrayList<>(ALL);
            carousel.next(all);
            assertEquals("Seed " + seed, ALL, all);
            List<String> bad = new ArrayList<>(BAD);
            carousel.next(bad);
            assertEquals("Seed " + seed, BAD, bad);
        }
    }

    /** Stands for the folder: every file loads except the bad ones. It records the names it was asked for. */
    private static class FakeLoader implements Carousel.Loader<String> {
        final Set<String> bad;
        final List<String> asked = new ArrayList<>();

        FakeLoader(List<String> bad) {
            this.bad = new HashSet<>(bad);
        }

        @Override
        public String load(String name) {
            asked.add(name);
            return bad.contains(name) ? null : imageOf(name);
        }
    }

    private static String imageOf(String name) {
        return "image of " + name;
    }

    private static Carousel<String> carousel(int seed, FakeLoader loader) {
        return new Carousel<>(new PhotoOrder(new Random(seed)), loader);
    }

    /** Makes as many changes as asked, and gives the names shown in order. Leaves what the last one asked for. */
    private static List<String> show(Carousel<String> carousel, FakeLoader loader, List<String> names, int count) {
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            loader.asked.clear();
            Carousel.Photo<String> photo = carousel.next(names);
            assertNotNull("Nothing to show, asked for " + loader.asked, photo);
            assertEquals(imageOf(photo.name), photo.image);
            assertNoneAskedTwice("Change " + i, loader.asked);
            carousel.shown(photo);
            shown.add(photo.name);
        }
        return shown;
    }

    private static List<String> join(List<String> some, List<String> others) {
        List<String> result = new ArrayList<>(some);
        result.addAll(others);
        return result;
    }

    private static void assertPhoto(String message, String name, Carousel.Photo<String> photo) {
        assertNotNull(message, photo);
        assertEquals(message, name, photo.name);
        assertEquals(message, imageOf(name), photo.image);
    }

    private static void assertNoneAskedTwice(String message, List<String> asked) {
        assertEquals(message + ": " + asked, new HashSet<>(asked).size(), asked.size());
    }

    /** Compares sorted lists, not sets, so that a repeated name is noticed. */
    private static void assertSameNames(String message, List<String> expected, List<String> actual) {
        List<String> sortedExpected = new ArrayList<>(expected);
        List<String> sortedActual = new ArrayList<>(actual);
        Collections.sort(sortedExpected);
        Collections.sort(sortedActual);
        assertEquals(message, sortedExpected, sortedActual);
    }
}
