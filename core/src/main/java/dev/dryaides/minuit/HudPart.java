package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;
import java.util.function.BooleanSupplier;

/**
 * One overlay on the game's HUD, drawn every frame outside any screen by {@link HudLayer}: a bar, a counter, a
 * small panel, or any component through {@link HudWidget}. It wears the theme the player picked for
 * {@link #modId}. The layer places it from its {@link HudAnchor} and offset, clear of the vanilla HUD and of the
 * parts placed before it.
 *
 * <p>Render thread only. Set the anchor, offset and z order before {@link HudLayer#add}; {@link #at} may move
 * it later.
 */
@Incubating
public abstract class HudPart {

    private static final BooleanSupplier ALWAYS = () -> true;
    static final long HOLD_MS = 2500L;
    static final long SLIDE_MS = 200L;

    public final String modId;
    public final String id;
    final String key;
    HudAnchor anchor;
    int dx;
    int dy;
    int z;
    BooleanSupplier visible = ALWAYS;
    protected int w;
    protected int h;

    int x;
    int y;
    boolean shown;
    boolean resized = true;
    Theme theme;
    private int fontSeen = -1;
    int modes = 1 << HudMode.FULL.ordinal();
    long wokeAt = Long.MIN_VALUE;
    float presence;
    /** False for a part that shows and leaves in place, fading by itself: no slide and no fade from the layer. */
    boolean slides = true;
    boolean placed;
    float move = 1F;
    float fromX;
    float fromY;
    float drawX;
    float drawY;
    private long frameAt = Long.MIN_VALUE;
    private float frameTicks = 1F;

    protected HudPart(String modId, String id, HudAnchor anchor, int w, int h) {
        this.modId = modId;
        this.id = id;
        this.key = "hud/" + modId + ":" + id;
        this.anchor = anchor;
        this.w = w;
        this.h = h;
    }

    /** Moves the part to {@code anchor}, {@code dx} and {@code dy} GUI pixels from its origin (right and down). */
    public HudPart at(HudAnchor anchor, int dx, int dy) {
        this.anchor = anchor;
        this.dx = dx;
        this.dy = dy;
        this.resized = true;
        return this;
    }

    /** Draw order among parts, higher on top; set before {@link HudLayer#add}. */
    public HudPart z(int order) {
        this.z = order;
        return this;
    }

    /** Shows the part only while {@code when} answers true; asked once per frame. */
    public HudPart visibleWhen(BooleanSupplier when) {
        this.visible = when == null ? ALWAYS : when;
        return this;
    }

    /**
     * The {@link HudMode}s the part draws in; {@link HudMode#FULL} alone by default. Kept in MINIMAL, it reads
     * {@link #compact()} in {@link #update} and {@link #size}s itself smaller; kept in IMMERSIVE, it shows after
     * each {@link #wake()}. HIDDEN draws nothing, whatever this holds.
     */
    public HudPart showIn(HudMode... modes) {
        int bits = 0;
        for (HudMode m : modes) {
            if (m != null) {
                bits |= 1 << m.ordinal();
            }
        }
        this.modes = bits;
        return this;
    }

    public boolean showsIn(HudMode mode) {
        return mode != HudMode.HIDDEN && (this.modes & 1 << mode.ordinal()) != 0;
    }

    /**
     * In {@link HudMode#IMMERSIVE}: shows the part now and keeps it 2.5 s after the last wake, then
     * it slides away. Call it when the value matters (it changed, crossed a threshold); {@link HudBar},
     * {@link HudCounter} and {@link HudCountdown} call it themselves. Nothing happens in the other modes.
     */
    public void wake() {
        this.wokeAt = Redraw.quietClock();
        Redraw.ask();
    }

    /** Whether the HUD draws in {@link HudMode#MINIMAL}: draw the compact form. */
    protected static boolean compact() {
        return HudLayer.mode() == HudMode.MINIMAL;
    }

    boolean awake(long now) {
        return this.wokeAt != Long.MIN_VALUE && now - this.wokeAt < HOLD_MS;
    }

    /** Changes the size; the layer places the parts again on the next frame. */
    protected final void size(int width, int height) {
        if (width != this.w || height != this.h) {
            this.w = width;
            this.h = height;
            this.resized = true;
        }
    }

    /**
     * Once per frame while visible, before placing and drawing: read the game's state, measure text that changed.
     * Called often: allocate nothing unless something changed.
     */
    protected void update(Draw d, float partial) {
    }

    /** Counts the time since this part's last frame; a part just shown counts one tick. */
    final void frame(boolean visible) {
        if (!this.shown) {
            this.frameAt = Long.MIN_VALUE;
        }
        if (!visible) {
            this.frameAt = Long.MIN_VALUE;
            return;
        }
        long now = BaseComponent.clock().getAsLong();
        this.frameTicks = this.frameAt == Long.MIN_VALUE ? 1F : Math.max(0F, (now - this.frameAt) / 50F);
        this.frameAt = now;
    }

    /**
     * Game ticks (50 ms) since this part's previous HUD frame, the step a screen component gets as its
     * {@code partial}: a count-up or a rising "+N" moves by it each frame. One on the first frame shown.
     */
    @Incubating
    protected final float frameTicks() {
        return this.frameTicks;
    }

    /** {@link #frameTicks()} in seconds. */
    @Incubating
    protected final float frameSeconds() {
        return this.frameTicks / 20F;
    }

    /** True once after the game's font changed (and on the first call): measured text must be measured again. */
    protected final boolean fontChanged() {
        int now = TextMeasure.fontGeneration();
        if (now == this.fontSeen) {
            return false;
        }
        this.fontSeen = now;
        return true;
    }

    /** Draws the part with its top left at ({@code x}, {@code y}), whole GUI pixels. */
    protected abstract void draw(Draw d, Theme theme, int x, int y, float partial);

    public HudAnchor anchor() {
        return this.anchor;
    }

    /** Where the last layout put it. */
    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }

    public int width() {
        return this.w;
    }

    public int height() {
        return this.h;
    }

    /** Whether it drew on the last frame. */
    public boolean shown() {
        return this.shown;
    }
}
