package dev.dryaides.minuit;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Where a hovered cut text has scrolled to: it shows its start for {@link #START_PAUSE_MS}, moves left at
 * {@link #SPEED} GUI pixels a second until its end meets the room's right edge, holds there for
 * {@link #END_PAUSE_MS}, then starts over from its start. A restart beats a loop with a gap: the reader gets the
 * first words back alone, never the tail and the head side by side as if they were one sentence.
 */
final class CutScroll {
    static final int SPEED = 30;
    static final int START_PAUSE_MS = 1000;
    static final int END_PAUSE_MS = 1500;
    /** A text not drawn hovered for this long has been left: its next hover starts from its start. */
    private static final long LEFT_MS = 150;

    /** Per full text: the time its hover began and the last time it was drawn hovered. */
    private static final Map<String, long[]> HOVERS = new HashMap<>();

    private CutScroll() {
    }

    /** How far left, in GUI pixels, a text {@code travel} pixels wider than its room is drawn {@code ms} into its hover. */
    static float offset(long ms, int travel) {
        if (travel <= 0 || ms < START_PAUSE_MS) {
            return 0F;
        }
        long moving = travel * 1000L / SPEED;
        long t = ms % (START_PAUSE_MS + moving + END_PAUSE_MS);
        if (t < START_PAUSE_MS) {
            return 0F;
        }
        return Math.min(travel, (t - START_PAUSE_MS) * SPEED / 1000F);
    }

    /** The offset of {@code full}, drawn hovered at {@code now}. */
    static float offsetOf(String full, int travel, long now) {
        synchronized (HOVERS) {
            Iterator<long[]> it = HOVERS.values().iterator();
            while (it.hasNext()) {
                if (now - it.next()[1] > LEFT_MS) {
                    it.remove();
                }
            }
            long[] hover = HOVERS.get(full);
            if (hover == null) {
                hover = new long[] {now, now};
                HOVERS.put(full, hover);
            }
            hover[1] = now;
            return offset(now - hover[0], travel);
        }
    }
}
