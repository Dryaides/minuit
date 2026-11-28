package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Markers on places in the world, drawn where the place sits on screen: a diamond in the marker's colour (the
 * theme's accent when none is given) or an icon, the label above and the distance below. A place outside the view,
 * behind the player included, sticks to the screen's edge on the side to turn to, with an arrow pointing out and its
 * distance. The part draws over the whole HUD and projects with the camera the loader side feeds each frame
 * ({@link VanillaHud#camera}); with no camera it shows nothing.
 *
 * <p>{@link #direction} marks a direction instead of a place (a velocity vector, a heading) and {@link #within}
 * shrinks the part to a movable box that markers stick to, so a marker that leaves the middle of the view stays
 * beside it.
 *
 * <pre>{@code
 * HudWaypoint marks = HudLayer.main().add(new HudWaypoint("mymod", "marks"));
 * marks.waypoint("home", 120.5, 70, -48.5, "Home", 0xFFE0B030);
 * marks.icon("home", IconArt.item("minecraft:red_bed"));
 *
 * HudWaypoint flight = HudLayer.main().add(new HudWaypoint("mymod", "fpm").within(120, 90));
 * flight.direction("vel", vx, vy, vz, "", 0).icon("vel", myPathSymbol);   // once
 * flight.direction("vel", vx, vy, vz, "", 0);                              // each frame
 * }</pre>
 */
@Incubating
public class HudWaypoint extends HudPart {

    private static final int DIAMOND = 9;
    private static final int MARGIN = 14;
    private static final int SHADOW = 0xFF3F3F3F;

    /** One marker, a place or a direction from the eye, updated in place so a frame allocates nothing. */
    private static final class Entry {
        final String id;
        double x;
        double y;
        double z;
        boolean direction;
        boolean distance;
        boolean fresh = true;
        String label = "";
        int color;
        IconArt icon;
        int distFor = -1;
        String distText;

        Entry(String id) {
            this.id = id;
        }
    }

    private final List<Entry> points = new ArrayList<>();
    private final HudCamera.Point at = new HudCamera.Point();
    private final float[] edge = new float[2];
    private float hideWithin;
    private boolean boxed;

    public HudWaypoint(String modId, String id) {
        super(modId, id, HudAnchor.TOP_LEFT, 1, 1);
        this.slides = false;
        this.visible = () -> !this.points.isEmpty();
    }

    @Override
    protected boolean needsCamera() {
        return !this.points.isEmpty();
    }

    /**
     * Makes the part a {@code width} by {@code height} box (at least 32 by 32), centred on the screen unless moved,
     * that the player can move and scale in the HUD editor. Markers are still placed from the whole screen's view, but
     * one outside the box sticks to the box's edge with its arrow. Without this the part covers the whole screen and
     * is not editable.
     */
    public HudWaypoint within(int width, int height) {
        this.boxed = true;
        at(HudAnchor.CENTER, 0, 0);
        size(Math.max(32, width), Math.max(32, height));
        return this;
    }

    /** Adds or moves the waypoint {@code id}, keeping its icon. */
    public HudWaypoint waypoint(String id, double x, double y, double z, String label, int color) {
        Entry e = entry(id);
        kind(e, false);
        set(e, x, y, z, label, color);
        return this;
    }

    /**
     * Adds or moves the marker {@code id} on a direction from the eye along ({@code dx}, {@code dy}, {@code dz}), of
     * any length: a point at infinity with no distance text, for a velocity or a heading. An id already there updates
     * in place, so this can run every frame without allocating; its icon stays. {@code color} 0 is the accent.
     */
    public HudWaypoint direction(String id, double dx, double dy, double dz, String label, int color) {
        Entry e = entry(id);
        kind(e, true);
        set(e, dx, dy, dz, label, color);
        return this;
    }

    /**
     * Shows or hides the distance under the waypoint {@code id}, shown by default; the choice lasts across the
     * per-frame {@link #waypoint} updates. A direction has no distance, so a direction's id is ignored.
     */
    public HudWaypoint distance(String id, boolean shown) {
        int i = indexOf(id);
        if (i >= 0 && !this.points.get(i).direction) {
            this.points.get(i).distance = shown;
        }
        return this;
    }

    private Entry entry(String id) {
        Objects.requireNonNull(id, "id");
        int i = indexOf(id);
        if (i >= 0) {
            return this.points.get(i);
        }
        Entry e = new Entry(id);
        this.points.add(e);
        return e;
    }

    private static void kind(Entry e, boolean direction) {
        if (e.fresh || e.direction != direction) {
            e.direction = direction;
            e.distance = !direction;
            e.fresh = false;
        }
    }

    private static void set(Entry e, double x, double y, double z, String label, int color) {
        e.x = x;
        e.y = y;
        e.z = z;
        e.label = label == null ? "" : label;
        e.color = color;
    }

    /** Draws {@code icon} (16 px, item or glyph) for the waypoint instead of the diamond; null for the diamond. */
    public HudWaypoint icon(String id, IconArt icon) {
        int i = indexOf(id);
        if (i >= 0) {
            this.points.get(i).icon = icon;
        }
        return this;
    }

    /** Hides waypoints closer than {@code blocks}, 0 (never) by default: one reached need not cover the view. Directions stay. */
    public HudWaypoint hideWithin(float blocks) {
        this.hideWithin = Math.max(0F, blocks);
        return this;
    }

    public HudWaypoint remove(String id) {
        int i = indexOf(id);
        if (i >= 0) {
            this.points.remove(i);
        }
        return this;
    }

    public HudWaypoint clearWaypoints() {
        this.points.clear();
        return this;
    }

    private int indexOf(String id) {
        for (int i = 0; i < this.points.size(); i++) {
            if (this.points.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        float k = this.boxed ? this.k : 1F;
        float bx = this.boxed ? x : 0F;
        float by = this.boxed ? y : 0F;
        float bw = this.boxed ? this.w : layerWidth();
        float bh = this.boxed ? this.h : layerHeight();
        float margin = Math.min(MARGIN, Math.min(bw, bh) / 4F);
        for (int i = 0; i < this.points.size(); i++) {
            Entry w = this.points.get(i);
            boolean placed = w.direction ? projectDirection(w.x, w.y, w.z, this.at) : project(w.x, w.y, w.z, this.at);
            if (!placed || !w.direction && this.at.distance() < this.hideWithin) {
                continue;
            }
            int color = w.color == 0 ? p.accent() : w.color;
            IconArt icon = w.icon;
            String distance = w.distance ? distanceText(w, Math.round(this.at.distance())) : null;
            float lx = this.at.x() / k;
            float ly = this.at.y() / k;
            if (!this.at.behind() && lx >= bx && lx <= bx + bw && ly >= by && ly <= by + bh) {
                int cx = Math.round(lx);
                int cy = Math.round(ly);
                mark(d, icon, cx, cy, color, p.shadow());
                if (!w.label.isEmpty()) {
                    shadowed(d, w.label, cx - d.width(w.label) / 2, cy - DIAMOND / 2 - 11, 0xFFFFFFFF);
                }
                if (distance != null) {
                    shadowed(d, distance, cx - d.width(distance) / 2, cy + DIAMOND / 2 + 3, 0xFFFFFFFF);
                }
                continue;
            }
            float dirX = this.at.dirX();
            float dirY = this.at.dirY();
            if (!this.at.behind()) {
                float ox = lx - (bx + bw / 2F);
                float oy = ly - (by + bh / 2F);
                float len = (float) Math.sqrt(ox * ox + oy * oy);
                if (len > 1e-6F) {
                    dirX = ox / len;
                    dirY = oy / len;
                }
            }
            HudCamera.edge(dirX, dirY, bw, bh, margin, this.edge);
            int cx = Math.round(bx + this.edge[0]);
            int cy = Math.round(by + this.edge[1]);
            int sx = Math.abs(dirX) < 0.38F ? 0 : dirX > 0F ? 1 : -1;
            int sy = Math.abs(dirY) < 0.38F ? 0 : dirY > 0F ? 1 : -1;
            mark(d, icon, cx, cy, Shapes.alpha(color, 0xC0), p.shadow());
            arrow(d, cx + sx * 11, cy + sy * 11, sx, sy, color, p.shadow());
            if (distance != null) {
                int tw = d.width(distance);
                int tx = sx > 0 ? cx - 9 - tw : sx < 0 ? cx + 9 : cx - tw / 2;
                int ty = sx != 0 ? cy - 4 : sy > 0 ? cy - 9 - 9 : cy + 9;
                shadowed(d, distance, tx, ty, 0xFFFFFFFF);
            }
        }
    }

    private static final int CACHED = 1024;
    private final String[] distanceTexts = new String[CACHED];

    private String distanceText(Entry e, int blocks) {
        if (blocks < 0 || blocks >= CACHED) {
            if (blocks != e.distFor || e.distText == null) {
                e.distFor = blocks;
                e.distText = blocks + "m";
            }
            return e.distText;
        }
        String text = this.distanceTexts[blocks];
        if (text == null) {
            text = blocks + "m";
            this.distanceTexts[blocks] = text;
        }
        return text;
    }

    private static void shadowed(Draw d, String text, int x, int y, int color) {
        d.text(text, x + 1, y + 1, SHADOW);
        d.text(text, x, y, color);
    }

    private static void mark(Draw d, IconArt icon, int cx, int cy, int color, int edge) {
        if (icon != null) {
            d.icon(icon, cx - icon.width() / 2, cy - icon.height() / 2, 0xFFFFFFFF);
            return;
        }
        int top = cy - DIAMOND / 2;
        for (int row = 0; row < DIAMOND; row++) {
            int half = row <= DIAMOND / 2 ? row : DIAMOND - 1 - row;
            d.fill(cx - half - 1, top + row, cx + half + 2, top + row + 1, edge);
            if (half > 0) {
                d.fill(cx - half, top + row, cx + half + 1, top + row + 1, color);
            }
        }
        d.fill(cx - 1, cy - 2, cx, cy - 1, Shapes.mix(color, 0xFFFFFFFF, 0.5F));
    }

    private static void arrow(Draw d, int tx, int ty, int sx, int sy, int color, int edge) {
        boolean corner = sx != 0 && sy != 0;
        int depth = corner ? 6 : 5;
        for (int k = 0; k < depth; k++) {
            int half = corner ? depth - 1 - k : k;
            for (int s = corner ? 0 : -half; s <= half; s++) {
                int px;
                int py;
                if (corner) {
                    px = tx - sx * k;
                    py = ty - sy * s;
                } else if (sx != 0) {
                    px = tx - sx * k;
                    py = ty + s;
                } else {
                    px = tx + s;
                    py = ty - sy * k;
                }
                boolean rim = corner ? k == 0 || s == 0 || s == half : Math.abs(s) == half || k == depth - 1;
                d.fill(px, py, px + 1, py + 1, rim ? edge : color);
            }
        }
    }
}
