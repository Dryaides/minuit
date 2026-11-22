package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Bubble;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.client.WorldBubbles;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.port.CameraPose;
import dev.dryaides.minuit.internal.port.Speaker;
import dev.dryaides.minuit.internal.port.WorldView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One frame of {@link WorldBubbles}: drops the expired and the gone, places each speaker's stack over its
 * mouth and draws the stacks far to near. On the HUD rather than in the world so the words are
 * the crisp GUI font at any distance; the price is that a bubble shows through a wall, which the
 * range of whoever says it bounds. Render thread only. Not API.
 */
public final class BubbleFrame {

    /**
     * Over the feet plus the collision box: the top of a name tag, which vanilla draws 0.5 over the
     * box and about 0.25 tall, so the tail stops above the name instead of on it.
     */
    private static final double NAME_TAG_TOP = 0.85;

    /** Pixels between two bubbles stacked over one speaker. */
    static final int STACK_GAP = 2;
    /** How long the older bubbles take to move up when a new one comes under them. */
    static final float RISE_MILLIS = 180F;

    /**
     * One speaker's live bubbles, oldest first, with the point they hang from this frame. Kept across frames while
     * the speaker has the same stack, so the wrapped lines and the boxes are only redone when the stack or the
     * place changes.
     */
    private static final class Shown {
        List<WorldBubbles.Said> stack;
        List<String>[] lines;
        Box[] boxes;
        int[] lifts;
        int anchorX = Integer.MIN_VALUE;
        int anchorY;
        int screenW;
        int screenH;
        double x;
        double y;
        double z;
        double distance;

        @SuppressWarnings("unchecked")
        void use(List<WorldBubbles.Said> stack) {
            if (this.stack == stack) {
                return;
            }
            this.stack = stack;
            lines = new List[stack.size()];
            boxes = new Box[stack.size()];
            lifts = new int[stack.size()];
            anchorX = Integer.MIN_VALUE;
        }
    }

    /** Per speaker, dropped once it says nothing. */
    private static final Map<Integer, Shown> CACHE = new HashMap<>();
    private static final List<Shown> SHOWN = new ArrayList<>();
    private static final Comparator<Shown> FAR_FIRST = Comparator.comparingDouble((Shown entry) -> -entry.distance);

    private BubbleFrame() {
    }

    /**
     * Where the tail points, in blocks over the feet: 30 % above the eyes. The collision box is no
     * guide (a parrot sitting on a post is 0.9 tall but its crest is at 0.6, and the bubble floated a
     * parrot-height over it); the eyes follow the head, sitting or sneaking.
     */
    static double mouthHeight(Speaker speaker) {
        double mouth = speaker.eyeHeight() * 1.3;
        if (!speaker.camera() && (speaker.player() || speaker.showsName())) {
            return Math.max(mouth, speaker.bbHeight() + NAME_TAG_TOP);
        }
        return mouth;
    }

    /** Twice the GUI size up to 4 blocks away, then shrinking with distance down to 60 %: a far speaker keeps a small bubble. */
    static float bubbleScale(double distance) {
        return (float) Maths.clamp(8.0 / Math.max(distance, 1.0E-3), 0.6, 2.0);
    }

    /** One frame of the world layer: the bubbles, then the {@link WorldTags} over them. */
    public static void draw(Draw d, WorldView view, float partial) {
        drawBubbles(d, view, partial);
        WorldTags.draw(d, view, partial);
    }

    private static void drawBubbles(Draw d, WorldView view, float partial) {
        if (WorldBubbles.quiet()) {
            return;
        }
        if (!view.inWorld()) {
            WorldBubbles.clearAll();
            return;
        }
        CameraPose camera = view.camera(partial);
        long now = System.currentTimeMillis();
        Map<Integer, List<WorldBubbles.Said>> stacks = WorldBubbles.stacks();
        for (List<WorldBubbles.Said> stack : stacks.values()) {
            for (WorldBubbles.Said said : stack) {
                if ((now - said.startMillis()) / 50F >= said.lifeTicks()) {
                    WorldBubbles.drop(said);
                }
            }
        }
        CACHE.keySet().removeIf(id -> !stacks.containsKey(id));
        List<Shown> shown = SHOWN;
        shown.clear();
        for (Map.Entry<Integer, List<WorldBubbles.Said>> e : stacks.entrySet()) {
            Speaker speaker = view.speaker(e.getKey(), partial);
            if (speaker == null || !speaker.alive()) {
                WorldBubbles.clear(e.getKey());
                CACHE.remove(e.getKey());
                continue;
            }
            if (speaker.camera() && view.firstPerson()) {
                continue;
            }
            double headY = speaker.y() + mouthHeight(speaker);
            double dx = speaker.x() - camera.x();
            double dy = headY - camera.y();
            double dz = speaker.z() - camera.z();
            Shown entry = CACHE.computeIfAbsent(e.getKey(), id -> new Shown());
            entry.use(e.getValue());
            entry.x = speaker.x();
            entry.y = headY;
            entry.z = speaker.z();
            entry.distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            shown.add(entry);
        }
        // Far ones first, so the nearest speaker's words are drawn on top.
        shown.sort(FAR_FIRST);
        int guiScale = Math.max(1, view.guiScale());
        boolean still = BaseComponent.reducedMotion();
        for (Shown entry : shown) {
            double[] ndc = view.project(entry.x, entry.y, entry.z);
            if (ndc[2] > 1.0 || Math.abs(ndc[0]) > 1.1 || Math.abs(ndc[1]) > 1.1) {
                continue;
            }
            // A whole number of screen pixels per bubble pixel, so the pixel-art bubble stays crisp.
            float scale = Math.max(1, Math.round(bubbleScale(entry.distance) * guiScale)) / (float) guiScale;
            int x = (int) Math.round((ndc[0] + 1.0) / 2.0 * camera.guiWidth() / scale);
            int y = (int) Math.round((1.0 - ndc[1]) / 2.0 * camera.guiHeight() / scale);
            d.push(0, 0, scale);
            drawStack(d, entry, x, y, (int) (camera.guiWidth() / scale), (int) (camera.guiHeight() / scale),
                    now, still);
            d.pop();
        }
        shown.clear();
    }

    /**
     * One speaker's bubbles, the newest by the head with the tail, each older one {@link #STACK_GAP} over the one
     * after it. A newer bubble lifts the ones above it by its height as it comes in, over {@link #RISE_MILLIS}, at
     * once under reduced motion.
     */
    public static void drawStack(Draw d, List<WorldBubbles.Said> stack, int x, int y, int screenW, int screenH, long now,
                          boolean still) {
        Shown entry = new Shown();
        entry.use(stack);
        drawStack(d, entry, x, y, screenW, screenH, now, still);
    }

    private static void drawStack(Draw d, Shown entry, int x, int y, int screenW, int screenH, long now,
                                  boolean still) {
        List<WorldBubbles.Said> stack = entry.stack;
        boolean moved = entry.anchorX != x || entry.anchorY != y || entry.screenW != screenW || entry.screenH != screenH;
        entry.anchorX = x;
        entry.anchorY = y;
        entry.screenW = screenW;
        entry.screenH = screenH;
        int lift = 0;
        for (int i = stack.size() - 1; i >= 0; i--) {
            WorldBubbles.Said said = stack.get(i);
            List<String> lines = entry.lines[i];
            if (lines == null) {
                lines = Bubble.wrap(d, said.text(), Bubble.MAX_LINE_WIDTH, Bubble.MAX_LINES);
                entry.lines[i] = lines;
            }
            Box box = entry.boxes[i];
            if (box == null || moved || entry.lifts[i] != lift) {
                Box at = Bubble.box(d, lines, x, y, screenW, screenH);
                box = lift == 0 ? at : new Box(at.name(), at.x(), at.y() - lift, at.w(), at.h());
                entry.boxes[i] = box;
                entry.lifts[i] = lift;
            }
            float age = (now - said.startMillis()) / 50F;
            Bubble.draw(d, said.style(), lines, box, x, Bubble.alpha(age, said.lifeTicks()), i == stack.size() - 1);
            lift += Math.round((box.h() + STACK_GAP) * rise(now - said.startMillis(), still));
        }
    }

    /** 0 to 1 over {@link #RISE_MILLIS}, easing out; 1 at once when {@code still}. */
    static float rise(long millis, boolean still) {
        if (still) {
            return 1F;
        }
        float t = Maths.clamp(millis / RISE_MILLIS, 0F, 1F);
        return 1F - (1F - t) * (1F - t) * (1F - t);
    }
}
