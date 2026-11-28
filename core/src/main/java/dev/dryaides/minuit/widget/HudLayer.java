package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Ease;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.HudPlaces;
import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.ThemeGeneration;
import dev.dryaides.minuit.internal.UiScale;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.internal.port.ScreenBridge;
import java.util.Arrays;
import java.util.function.Function;

/**
 * The HUD parts of every mod, drawn by the loader side each frame outside any screen, between the game's HUD and
 * its chat. Mods add parts to {@link #main()}:
 *
 * <pre>{@code
 * HudBar thirst = new HudBar("mymod", "thirst", HudAnchor.BOTTOM_CENTER, 81).label("Thirst").tone(HudBar.Tone.ACCENT);
 * HudLayer.main().add(thirst.visibleWhen(() -> Thirst.enabled()));
 * ClientTickEvents.END_CLIENT_TICK.register(mc -> thirst.value(Thirst.level() / 20F));
 * }</pre>
 *
 * <p>Placement: per anchor, in the order added, a part starts at its anchor's origin plus its offset; while it
 * meets a box of the vanilla HUD ({@link VanillaHud}) or a part placed before, it moves past that box the way its
 * anchor pushes, 2 px clear; then it is clamped to the screen. Positions are whole pixels of the player's UI
 * scale ({@code MinuitClient.uiScaleSteps}), the vanilla boxes rounded outward to them. The layout runs
 * again only when the vanilla HUD, the screen size, the set of visible parts or a part's size changes.
 *
 * <p>The player moves, resizes and hides parts in the HUD editor ({@code MinuitClient.editHud}): a part the player
 * placed claims its box first, with no push, and the others move past it. A mod's later {@link HudPart#at} then
 * changes its default only.
 *
 * <p>Render thread only. Nothing is allocated per frame: arrays grow when parts are added.
 */
public final class HudLayer {

    /** Space between a part and what it moved past. */
    public static final int GAP = 2;

    private static final HudLayer MAIN = new HudLayer();

    private HudPart[] parts = new HudPart[0];
    private HudPart[] drawOrder = new HudPart[0];
    private int[] taken = new int[4 * 32];
    private int[] takenFor = new int[32];
    private int takenCount;
    private final VanillaHud last = new VanillaHud();
    private boolean laidOut;
    private Function<String, Theme> themes;
    private int themeGeneration = Integer.MIN_VALUE;
    private HudPlaces places;
    private boolean placesRead;
    private boolean editing;
    private String editFocus;
    private int stamp;
    private int effective = 1;
    private int largest = 1 + HudPlaces.SCALE_MAX;
    private float scale = 1F;
    private int logicalW;
    private int logicalH;
    private long lastFrame = Long.MIN_VALUE;
    private volatile boolean playerListHeld;
    private HudCamera camera = new HudCamera();

    /** The layer the game draws. */
    public static HudLayer main() {
        return MAIN;
    }

    /** Adds {@code part}, replacing one with the same mod and id. */
    public <P extends HudPart> P add(P part) {
        remove(part.modId, part.id);
        HudPart[] more = Arrays.copyOf(this.parts, this.parts.length + 1);
        more[more.length - 1] = part;
        part.layer = this;
        this.parts = more;
        HudPart[] order = Arrays.copyOf(more, more.length);
        // Stable, so equal z keeps the order added.
        Arrays.sort(order, (a, b) -> Integer.compare(a.z, b.z));
        this.drawOrder = order;
        this.laidOut = false;
        this.placesRead = false;
        return part;
    }

    /** Whether a part that projects world points has something to draw: the loader side builds the camera only then. */
    public boolean needsCamera() {
        for (HudPart p : this.parts) {
            if (p.needsCamera()) {
                return true;
            }
        }
        return false;
    }

    /** The camera of the last frame drawn; not ready until the loader side has fed one. */
    @Incubating
    public HudCamera camera() {
        return this.camera;
    }

    int logicalWidth() {
        return this.logicalW;
    }

    int logicalHeight() {
        return this.logicalH;
    }

    public boolean remove(String modId, String id) {
        for (int i = 0; i < this.parts.length; i++) {
            HudPart p = this.parts[i];
            if (p.modId.equals(modId) && p.id.equals(id)) {
                HudPart[] fewer = new HudPart[this.parts.length - 1];
                System.arraycopy(this.parts, 0, fewer, 0, i);
                System.arraycopy(this.parts, i + 1, fewer, i, fewer.length - i);
                this.parts = fewer;
                HudPart[] order = new HudPart[fewer.length];
                int n = 0;
                for (HudPart q : this.drawOrder) {
                    if (q != p) {
                        order[n++] = q;
                    }
                }
                this.drawOrder = order;
                this.laidOut = false;
                return true;
            }
        }
        return false;
    }

    public HudPart get(String modId, String id) {
        for (HudPart p : this.parts) {
            if (p.modId.equals(modId) && p.id.equals(id)) {
                return p;
            }
        }
        return null;
    }

    /**
     * The theme each part wears, by mod id; by default (or null) the game's lookup, {@link Themes#byId}. A bench
     * passes its own.
     */
    public HudLayer themes(Function<String, Theme> source) {
        this.themes = source;
        this.themeGeneration = Integer.MIN_VALUE;
        return this;
    }

    /** Places the parts again on the next frame. */
    public void relayout() {
        this.laidOut = false;
    }

    HudLayer places(HudPlaces store) {
        this.places = store;
        this.placesRead = false;
        return this;
    }

    HudPlaces places() {
        return this.places != null ? this.places : HostState.hudPlaces();
    }

    void placesChanged() {
        this.placesRead = false;
    }

    void editing(boolean on, String focus) {
        this.editing = on;
        this.editFocus = focus;
        this.laidOut = false;
    }

    boolean edits(HudPart p) {
        return this.editing && (this.editFocus == null || this.editFocus.equals(p.modId));
    }

    HudPart[] partArray() {
        return this.parts;
    }

    /** Every part added, in the order added. */
    public java.util.List<HudPart> parts() {
        return java.util.List.of(this.parts);
    }

    float scale() {
        return this.scale;
    }

    int effectiveScale() {
        return this.effective;
    }

    int largestScale() {
        return this.largest;
    }

    VanillaHud vanilla() {
        return this.last;
    }

    /**
     * True on the frames where the game shows its player list, as the last {@link VanillaHud} handed to
     * {@link #render} said: a part on the mod's own panel can follow it with
     * {@code visibleWhen(HudLayer.main()::playerListHeld)}.
     */
    @Incubating
    public boolean playerListHeld() {
        return this.playerListHeld;
    }

    /** True while no mod has a part: {@link #render} would draw nothing, so the loader side may skip reading the game. */
    @Incubating
    public boolean idle() {
        return this.parts.length == 0;
    }

    /**
     * The mode drawn now: {@link HudMode#HIDDEN} while the game's HUD is hidden (F1), else the player's pick
     * ({@code MinuitClient.hudMode}). Screens may read it too.
     */
    public static HudMode mode() {
        ScreenBridge screens = Platform.screens();
        return screens != null && screens.hudHidden() ? HudMode.HIDDEN : HostState.hudMode();
    }

    /**
     * One frame: updates the visible parts, places them if anything moved, draws them in z order under the
     * player's UI scale. Parts slide in from their anchor's side when they appear, slide out when they leave, and
     * glide to a new place after a layout; instant under reduced motion.
     */
    @Incubating
    public void render(Draw d, VanillaHud hud, float partial) {
        this.playerListHeld = hud.playerList();
        this.camera = hud.camera;
        if (hud.hidden() && !this.editing || this.parts.length == 0) {
            for (HudPart p : this.parts) {
                p.shown = false;
                p.placed = false;
            }
            return;
        }
        int generation = ThemeGeneration.get();
        if (generation != this.themeGeneration) {
            for (HudPart p : this.parts) {
                p.theme = null;
            }
            this.themeGeneration = generation;
        }
        if (!this.placesRead) {
            HudPlaces store = places();
            for (HudPart p : this.parts) {
                p.place = store.get(p.modId, p.id);
            }
            this.placesRead = true;
            this.laidOut = false;
        }
        HudMode mode = HostState.hudMode();
        long now = Redraw.quietClock();
        float step = BaseComponent.reducedMotion() || this.lastFrame == Long.MIN_VALUE ? 1F
                : Math.max(0F, Math.min(1F, (now - this.lastFrame) / (float) HudPart.SLIDE_MS));
        this.lastFrame = now;
        int g = d.guiScale();
        float s = UiScale.factor(g, HostState.uiScaleSteps(), hud.guiWidth(), hud.guiHeight());
        int e = g <= 0 ? 1 : UiScale.effective(g, HostState.uiScaleSteps(), hud.guiWidth(), hud.guiHeight());
        int most = g <= 0 ? 1 + HudPlaces.SCALE_MAX : Math.max(e, UiScale.maxScale(hud.guiWidth() * g, hud.guiHeight() * g));
        boolean rescaled = s != this.scale || e != this.effective;
        this.effective = e;
        this.largest = most;
        boolean layout = !this.laidOut || !this.last.sameAs(hud) || rescaled;
        boolean moving = false;
        for (HudPart p : this.parts) {
            boolean visible = p.visible.getAsBoolean();
            p.frame(visible);
            if (visible) {
                p.update(d, partial);
            }
            boolean wanted = edits(p) || !p.place.hides() && visible && p.showsIn(mode)
                    && (mode != HudMode.IMMERSIVE || p.awake(now));
            int pe = Math.max(1, Math.min(most, e + p.place.steps()));
            float k = pe / (float) e;
            if (k != p.k) {
                p.k = k;
                p.resized = true;
            }
            float to = wanted ? 1F : 0F;
            if (p.presence != to) {
                // In the editor a part shows at once: the paused game's clock would hold its slide in.
                float by = this.editing ? 1F : step;
                p.presence = to > p.presence ? Math.min(to, p.presence + by) : Math.max(to, p.presence - by);
                moving = true;
            }
            boolean shown = p.presence > 0F;
            if (shown != p.shown || shown && p.resized) {
                layout = true;
            }
            p.shown = shown;
            if (!shown) {
                p.placed = false;
            }
        }
        if (layout) {
            layout(hud, s, rescaled);
        }
        boolean dims = this.editing && this.editFocus != null;
        int sw = this.logicalW;
        int sh = this.logicalH;
        d.push(0F, 0F, s);
        for (HudPart p : this.drawOrder) {
            if (!p.shown) {
                continue;
            }
            if (p.move < 1F) {
                p.move = Math.min(1F, p.move + step);
                moving = true;
            }
            float m = (float) Ease.outCubic(p.move);
            p.drawX = p.fromX + (p.x - p.fromX) * m;
            p.drawY = p.fromY + (p.y - p.fromY) * m;
            float here = p.slides ? (float) Ease.outCubic(p.presence) : 1F;
            float away = 1F - here;
            HudAnchor side = p.place.placed() ? p.place.anchor() : p.anchor;
            int sx = side.slideX();
            int sy = side.slideY();
            float ox = sx < 0 ? -(p.drawX + p.bw) : sx > 0 ? sw - p.drawX : 0F;
            float oy = sy < 0 ? -(p.drawY + p.bh) : sy > 0 ? sh - p.drawY : 0F;
            if (p.theme == null) {
                Function<String, Theme> source = this.themes != null ? this.themes : HostState.hudThemes();
                if (source == null) {
                    continue;
                }
                p.theme = source.apply(p.modId);
            }
            float alpha = here;
            if (this.editing) {
                alpha *= p.place.hides() ? 0.35F : dims && !edits(p) ? 0.5F : 1F;
            }
            d.pushAlpha(alpha);
            boolean onFace = d.onFace(false);
            float px = p.drawX + ox * away;
            float py = p.drawY + oy * away;
            if (p.k == 1F) {
                p.draw(d, p.theme, Math.round(px), Math.round(py), partial);
            } else {
                d.push(0F, 0F, p.k);
                p.draw(d, p.theme, Math.round(px / p.k), Math.round(py / p.k), partial);
                d.pop();
            }
            d.onFace(onFace);
            d.popAlpha();
        }
        d.pop();
        if (moving) {
            Redraw.ask();
        }
    }

    private void layout(VanillaHud hud, float s, boolean rescaled) {
        hud.reserve();
        int needed = 4 * (hud.count() + this.parts.length);
        if (this.taken.length < needed) {
            this.taken = new int[needed];
            this.takenFor = new int[needed / 4];
        }
        this.takenCount = 0;
        for (int i = 0; i < hud.count(); i++) {
            take((int) Math.floor(hud.x0(i) / s), (int) Math.floor(hud.y0(i) / s),
                    (int) Math.ceil(hud.x1(i) / s), (int) Math.ceil(hud.y1(i) / s), hud.anchors(i));
        }
        int sw = (int) (hud.guiWidth() / s);
        int sh = (int) (hud.guiHeight() / s);
        int now = ++this.stamp;
        for (HudPart p : this.parts) {
            if (p.shown) {
                p.resized = false;
                p.bw = (int) Math.ceil(p.w * p.k);
                p.bh = (int) Math.ceil(p.h * p.k);
            }
        }
        for (HudPart p : this.parts) {
            if (p.shown && p.place.placed()) {
                HudAnchor a = p.place.anchor();
                put(p, a.originX(sw, p.bw) + p.place.dx(), a.originY(sh, p.bh) + p.place.dy(), sw, sh, rescaled, now);
                follow(p, sw, sh, rescaled, now);
            }
        }
        for (HudAnchor anchor : HudAnchor.values()) {
            for (HudPart p : this.parts) {
                if (!p.shown || p.laidAt == now || p.anchor != anchor || p.leader != null && p.leader.shown) {
                    continue;
                }
                int x = anchor.originX(sw, p.bw) + p.dx;
                int y = anchor.originY(sh, p.bh) + p.dy;
                int py = anchor.pushY();
                for (int guard = 0; guard <= this.takenCount; guard++) {
                    int hit = firstHit(x, y, p.bw, p.bh, 1 << anchor.ordinal());
                    if (hit < 0) {
                        break;
                    }
                    int b = 4 * hit;
                    if (py > 0) {
                        y = this.taken[b + 3] + GAP;
                    } else {
                        y = this.taken[b + 1] - GAP - p.bh;
                    }
                }
                put(p, x, y, sw, sh, rescaled, now);
                follow(p, sw, sh, rescaled, now);
            }
        }
        this.last.copyFrom(hud);
        this.scale = s;
        this.logicalW = sw;
        this.logicalH = sh;
        this.laidOut = true;
    }

    private void follow(HudPart leader, int sw, int sh, boolean rescaled, int now) {
        for (HudPart q : this.parts) {
            if (q.leader == leader && q.shown && q.laidAt != now && !q.place.placed()) {
                put(q, leader.x + q.ldx, leader.y + q.ldy, sw, sh, rescaled, now);
                follow(q, sw, sh, rescaled, now);
            }
        }
    }

    private void put(HudPart p, int x, int y, int sw, int sh, boolean rescaled, int now) {
        x = Math.max(0, Math.min(x, sw - p.bw));
        y = Math.max(0, Math.min(y, sh - p.bh));
        if (!p.placed || rescaled || this.editing) {
            p.fromX = x;
            p.fromY = y;
            p.move = 1F;
        } else if (x != p.x || y != p.y) {
            p.fromX = p.drawX;
            p.fromY = p.drawY;
            p.move = 0F;
        }
        p.placed = true;
        p.laidAt = now;
        p.x = x;
        p.y = y;
        if (!p.place.hides()) {
            take(x, y, x + p.bw, y + p.bh, -1);
        }
    }

    private int firstHit(int x, int y, int w, int h, int anchorBit) {
        for (int i = 0; i < this.takenCount; i++) {
            int b = 4 * i;
            if ((this.takenFor[i] & anchorBit) != 0 && x < this.taken[b + 2] && x + w > this.taken[b] && y < this.taken[b + 3] && y + h > this.taken[b + 1]) {
                return i;
            }
        }
        return -1;
    }

    private void take(int x0, int y0, int x1, int y1, int anchors) {
        this.takenFor[this.takenCount] = anchors;
        int b = 4 * this.takenCount++;
        this.taken[b] = x0;
        this.taken[b + 1] = y0;
        this.taken[b + 2] = x1;
        this.taken[b + 3] = y1;
    }
}
