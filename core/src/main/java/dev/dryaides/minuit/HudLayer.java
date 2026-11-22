package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.HostState;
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
 * again only when the vanilla HUD, the screen size, the set of visible parts or a part's size changes. A player
 * position from {@link #positions} pins a part where the player put it.
 *
 * <p>Render thread only. Nothing is allocated per frame: arrays grow when parts are added.
 */
@Incubating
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
    private LayoutStore positions;
    private float scale = 1F;
    private int logicalW;
    private int logicalH;
    private long lastFrame = Long.MIN_VALUE;
    private volatile boolean playerListHeld;

    /** The layer the game draws. */
    public static HudLayer main() {
        return MAIN;
    }

    /** Adds {@code part}, replacing one with the same mod and id. */
    public <P extends HudPart> P add(P part) {
        remove(part.modId, part.id);
        HudPart[] more = Arrays.copyOf(this.parts, this.parts.length + 1);
        more[more.length - 1] = part;
        this.parts = more;
        HudPart[] order = Arrays.copyOf(more, more.length);
        // Stable, so equal z keeps the order added.
        Arrays.sort(order, (a, b) -> Integer.compare(a.z, b.z));
        this.drawOrder = order;
        this.laidOut = false;
        return part;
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

    /**
     * Where the player moved parts, by the key {@code hud/<modId>:<id>}: a stored offset from the anchor's origin
     * replaces the mod's and pins the part (no push). Read on layout passes only. Null for none.
     */
    public HudLayer positions(LayoutStore store) {
        this.positions = store;
        this.laidOut = false;
        return this;
    }

    /** Places the parts again on the next frame, after a player moved one through {@link #positions}. */
    public void relayout() {
        this.laidOut = false;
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
    public void render(Draw d, VanillaHud hud, float partial) {
        this.playerListHeld = hud.playerList;
        if (hud.hidden || this.parts.length == 0) {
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
        HudMode mode = HostState.hudMode();
        long now = Redraw.quietClock();
        float step = BaseComponent.reducedMotion() || this.lastFrame == Long.MIN_VALUE ? 1F
                : Math.max(0F, Math.min(1F, (now - this.lastFrame) / (float) HudPart.SLIDE_MS));
        this.lastFrame = now;
        float s = UiScale.factor(d.guiScale(), HostState.uiScaleSteps(), hud.guiWidth, hud.guiHeight);
        boolean rescaled = s != this.scale;
        boolean layout = !this.laidOut || !this.last.sameAs(hud) || rescaled;
        boolean moving = false;
        for (HudPart p : this.parts) {
            boolean visible = p.visible.getAsBoolean();
            p.frame(visible);
            if (visible) {
                p.update(d, partial);
            }
            boolean wanted = visible && p.showsIn(mode) && (mode != HudMode.IMMERSIVE || p.awake(now));
            float to = wanted ? 1F : 0F;
            if (p.presence != to) {
                p.presence = to > p.presence ? Math.min(to, p.presence + step) : Math.max(to, p.presence - step);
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
            int sx = p.anchor.slideX();
            int sy = p.anchor.slideY();
            float ox = sx < 0 ? -(p.drawX + p.w) : sx > 0 ? sw - p.drawX : 0F;
            float oy = sy < 0 ? -(p.drawY + p.h) : sy > 0 ? sh - p.drawY : 0F;
            if (p.theme == null) {
                Function<String, Theme> source = this.themes != null ? this.themes : HostState.hudThemes();
                if (source == null) {
                    continue;
                }
                p.theme = source.apply(p.modId);
            }
            d.pushAlpha(here);
            p.draw(d, p.theme, Math.round(p.drawX + ox * away), Math.round(p.drawY + oy * away), partial);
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
        int sw = (int) (hud.guiWidth / s);
        int sh = (int) (hud.guiHeight / s);
        for (HudAnchor anchor : HudAnchor.values()) {
            for (HudPart p : this.parts) {
                if (!p.shown || p.anchor != anchor) {
                    continue;
                }
                p.resized = false;
                LayoutStore.Layout pinned = this.positions == null ? null : this.positions.get(p.key);
                int x = anchor.originX(sw, p.w) + (pinned != null ? pinned.dx() : p.dx);
                int y = anchor.originY(sh, p.h) + (pinned != null ? pinned.dy() : p.dy);
                if (pinned == null) {
                    int py = anchor.pushY();
                    // Each push leaves one box behind for good, so there are at most as many pushes as boxes.
                    for (int guard = 0; guard <= this.takenCount; guard++) {
                        int hit = firstHit(x, y, p.w, p.h, 1 << anchor.ordinal());
                        if (hit < 0) {
                            break;
                        }
                        int b = 4 * hit;
                        if (py > 0) {
                            y = this.taken[b + 3] + GAP;
                        } else {
                            y = this.taken[b + 1] - GAP - p.h;
                        }
                    }
                }
                x = Math.max(0, Math.min(x, sw - p.w));
                y = Math.max(0, Math.min(y, sh - p.h));
                if (!p.placed || rescaled) {
                    p.fromX = x;
                    p.fromY = y;
                    p.move = 1F;
                } else if (x != p.x || y != p.y) {
                    p.fromX = p.drawX;
                    p.fromY = p.drawY;
                    p.move = 0F;
                }
                p.placed = true;
                p.x = x;
                p.y = y;
                take(x, y, x + p.w, y + p.h, -1);
            }
        }
        this.last.copyFrom(hud);
        this.scale = s;
        this.logicalW = sw;
        this.logicalH = sh;
        this.laidOut = true;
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
