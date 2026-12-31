package xoom.frame.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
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

/** Follows the rounds with many seeds, so that no test passes by luck or fails at random. */
public class PhotoOrderTest {
    private static final int SEEDS = 200;
    private static final List<String> TEN = Arrays.asList("a.jpg", "b.jpg", "c.jpg", "d.jpg", "e.jpg", "f.jpg",
            "g.jpg", "h.jpg", "i.jpg", "j.jpg");

    @Test
    public void showsEveryPhotoOncePerRound() {
        for (int seed = 0; seed < SEEDS; seed++) {
            PhotoOrder order = new PhotoOrder(new Random(seed));
            for (int round = 1; round <= 3; round++) {
                assertSamePhotos("Seed " + seed + ", round " + round, TEN, show(order, TEN, 10));
            }
        }
    }

    @Test
    public void chanceChangesTheOrder() {
        Set<List<String>> rounds = new HashSet<>();
        Set<String> first = new HashSet<>();
        for (int seed = 0; seed < SEEDS; seed++) {
            List<String> round = show(new PhotoOrder(new Random(seed)), TEN, 10);
            rounds.add(round);
            first.add(round.get(0));
        }
        assertTrue("Only " + rounds.size() + " different rounds", rounds.size() > SEEDS / 2);
        assertEquals("Any photo can be the first", new HashSet<>(TEN), first);
    }

    @Test
    public void newRoundDoesNotStartWithTheLastPhoto() {
        for (int count = 2; count <= TEN.size(); count++) {
            List<String> names = TEN.subList(0, count);
            for (int seed = 0; seed < SEEDS; seed++) {
                PhotoOrder order = new PhotoOrder(new Random(seed));
                for (int round = 1; round <= 3; round++) {
                    String last = show(order, names, count).get(count - 1);
                    assertNotEquals("Seed " + seed + ", " + count + " photos", last, order.next(names));
                }
            }
        }
    }

    @Test
    public void repeatsTheOnlyPhoto() {
        List<String> only = Collections.singletonList("a.jpg");
        assertEquals(Collections.nCopies(5, "a.jpg"), show(new PhotoOrder(new Random(1)), only, 5));
    }

    @Test
    public void keepsAPhotoThatWasNotShownInTheRound() {
        for (int seed = 0; seed < SEEDS; seed++) {
            PhotoOrder order = new PhotoOrder(new Random(seed));
            List<String> seen = show(order, TEN, 4);
            // Chosen, but the app closes before it is seen.
            String chosen = order.next(TEN);
            List<String> rest = show(order, TEN, 6);
            assertTrue("Seed " + seed + " lost " + chosen, rest.contains(chosen));
            seen.addAll(rest);
            assertSamePhotos("Seed " + seed, TEN, seen);
        }
    }

    @Test
    public void addsANewPhotoToTheRound() {
        for (int seed = 0; seed < SEEDS; seed++) {
            // Up to 9 seen: the round is still open, even with a single photo pending.
            for (int before = 1; before < 10; before++) {
                PhotoOrder order = new PhotoOrder(new Random(seed));
                List<String> round = show(order, TEN, before);
                List<String> more = with(TEN, "new.jpg");
                round.addAll(show(order, more, 11 - before));
                assertSamePhotos("Seed " + seed + ", added after " + before, more, round);
                assertSamePhotos("Seed " + seed + ", next round", more, show(order, more, 11));
            }
        }
    }

    @Test
    public void leavesOutARemovedPhoto() {
        for (int seed = 0; seed < SEEDS; seed++) {
            for (int before = 1; before < 10; before++) {
                PhotoOrder order = new PhotoOrder(new Random(seed));
                List<String> round = show(order, TEN, before);
                List<String> pending = without(TEN, round);
                List<String> fewer = without(TEN, pending.subList(0, 1));
                round.addAll(show(order, fewer, 9 - before));
                assertSamePhotos("Seed " + seed + ", removed after " + before, fewer, round);
                assertSamePhotos("Seed " + seed + ", next round", fewer, show(order, fewer, 9));
            }
        }
    }

    @Test
    public void followsTheRoundWhenTheLastShownPhotoIsRemoved() {
        for (int seed = 0; seed < SEEDS; seed++) {
            // After 10 the round is over, so the photos left make a new one.
            for (int before = 1; before <= 10; before++) {
                PhotoOrder order = new PhotoOrder(new Random(seed));
                List<String> round = show(order, TEN, before);
                List<String> fewer = without(TEN, round.subList(before - 1, before));
                String message = "Seed " + seed + ", removed after " + before;
                assertSamePhotos(message, without(TEN, round), show(order, fewer, 10 - before));
                assertSamePhotos(message + ", next round", fewer, show(order, fewer, 9));
            }
        }
    }

    @Test
    public void addsAndRemovesInTheSameRound() {
        for (int seed = 0; seed < SEEDS; seed++) {
            PhotoOrder order = new PhotoOrder(new Random(seed));
            List<String> seen = show(order, TEN, 5);
            List<String> pending = without(TEN, seen);
            // One seen and one pending go away while another one arrives.
            List<String> now = with(without(TEN, Arrays.asList(seen.get(0), pending.get(0))), "new.jpg");
            assertSamePhotos("Seed " + seed, without(now, seen), show(order, now, 5));
            assertSamePhotos("Seed " + seed + ", next round", now, show(order, now, 9));
        }
    }

    @Test
    public void aFileThatNeverLoadsDoesNotHoldTheRound() {
        List<String> files = with(TEN, "broken.jpg");
        for (int seed = 0; seed < SEEDS; seed++) {
            PhotoOrder order = new PhotoOrder(new Random(seed));
            String last = null;
            for (int round = 1; round <= 3; round++) {
                List<String> shown = new ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    String name = order.next(files);
                    if (name.equals("broken.jpg")) {
                        // The caller asks again without it, and never records it.
                        name = order.next(TEN);
                    }
                    order.shown(name);
                    shown.add(name);
                }
                assertSamePhotos("Seed " + seed + ", round " + round, TEN, shown);
                assertNotEquals("Seed " + seed + ", round " + round, last, shown.get(0));
                last = shown.get(9);
            }
        }
    }

    @Test
    public void choosesNothingWithoutPhotos() {
        PhotoOrder order = new PhotoOrder(new Random(1));
        assertNull(order.next(Collections.<String>emptyList()));

        List<String> seen = show(order, TEN, 4);
        assertNull(order.next(Collections.<String>emptyList()));
        // When the photos come back, the round goes on.
        assertSamePhotos("After an empty folder", without(TEN, seen), show(order, TEN, 6));
    }

    /** Chooses and shows as many photos as asked, and gives them in order. */
    private static List<String> show(PhotoOrder order, List<String> names, int count) {
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String name = order.next(names);
            order.shown(name);
            shown.add(name);
        }
        return shown;
    }

    private static List<String> with(List<String> names, String added) {
        List<String> result = new ArrayList<>(names);
        result.add(added);
        return result;
    }

    private static List<String> without(List<String> names, List<String> removed) {
        List<String> result = new ArrayList<>(names);
        result.removeAll(removed);
        return result;
    }

    /** Compares sorted lists, not sets, so that a repeated photo is noticed. */
    private static void assertSamePhotos(String message, List<String> expected, List<String> actual) {
        List<String> sortedExpected = new ArrayList<>(expected);
        List<String> sortedActual = new ArrayList<>(actual);
        Collections.sort(sortedExpected);
        Collections.sort(sortedActual);
        assertEquals(message, sortedExpected, sortedActual);
    }
}
