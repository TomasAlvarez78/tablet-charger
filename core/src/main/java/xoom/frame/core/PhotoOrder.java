package xoom.frame.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Chooses photos at random, without repeating any until all of them were seen. */
public class PhotoOrder {
    private final Random random;
    private final Set<String> seen = new HashSet<>();
    private String last;

    public PhotoOrder(Random random) {
        this.random = random;
    }

    /**
     * Chooses one of the names, or null if there are none. It records nothing: the photo may not load, or the app may
     * close before it is seen.
     */
    public String next(List<String> names) {
        List<String> choices = new ArrayList<>(names);
        choices.removeAll(seen);
        if (choices.isEmpty()) {
            // All were seen, so this starts another round.
            choices.addAll(names);
            if (choices.size() > 1) {
                choices.remove(last);
            }
        }
        return choices.isEmpty() ? null : choices.get(random.nextInt(choices.size()));
    }

    /** Records the photo that appeared on the screen. */
    public void shown(String name) {
        if (!seen.add(name)) {
            // Seen photos are only chosen when none is left, so this one is the first of another round.
            seen.clear();
            seen.add(name);
        }
        last = name;
    }
}
