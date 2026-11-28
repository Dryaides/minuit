package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * A compass bar on the HUD: a strip that scrolls with the player's heading, with a tick every 15 degrees, the eight
 * wind letters, a caret at the centre and markers for places or mobs, each with its distance under the strip in white with the game's text shadow. A
 * marker past the edge of the view sticks to that edge, dimmed. Headings are compass degrees: 0 north, 90 east;
 * {@link #headingOfYaw} turns the game's yaw into one and {@link #bearing} gives a target's from two positions.
 *
 * <pre>{@code
 * HudCompass compass = HudLayer.main().add(new HudCompass("mymod", "compass", HudAnchor.TOP_CENTER, 180));
 * compass.heading(HudCompass.headingOfYaw(player.getYRot()));
 * compass.marker("home", HudCompass.bearing(px, pz, homeX, homeZ), distance, 0xFFE0B030);
 * }</pre>
 */
@Incubating
public class HudCompass extends HudPart {

    private static final String[] WINDS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final int PAD = 4;
    private static final int PIP = 7;
    private static final int STRIP = 14;
    private static final int UNDER = 9;

    /** A place on the bar: compass bearing in degrees, distance in blocks (below 0 for none), colour of its pip. */
    public record Marker(String id, float bearing, float distance, int color) {
    }

    private final List<Marker> markers = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private float heading;
    private float fov = 180F;

    /** @param width the whole bar in GUI pixels */
    public HudCompass(String modId, String id, HudAnchor anchor, int width) {
        super(modId, id, anchor, Math.max(40, width), PIP + 1 + STRIP + 1 + UNDER);
    }

    /** The way the player faces, compass degrees. */
    public HudCompass heading(float degrees) {
        this.heading = degrees;
        return this;
    }

    /** The degrees the bar spans from edge to edge, 180 by default. */
    public HudCompass fov(float degrees) {
        this.fov = Math.max(10F, Math.min(360F, degrees));
        return this;
    }

    /** Adds or moves the marker {@code id}. */
    public HudCompass marker(String id, float bearing, float distance, int color) {
        Marker m = new Marker(id, bearing, distance, color);
        for (int i = 0; i < this.markers.size(); i++) {
            if (this.markers.get(i).id().equals(id)) {
                if (!this.markers.get(i).equals(m)) {
                    this.markers.set(i, m);
                    this.labels.set(i, label(distance));
                }
                return this;
            }
        }
        this.markers.add(m);
        this.labels.add(label(distance));
        return this;
    }

    public HudCompass remove(String id) {
        for (int i = 0; i < this.markers.size(); i++) {
            if (this.markers.get(i).id().equals(id)) {
                this.markers.remove(i);
                this.labels.remove(i);
                return this;
            }
        }
        return this;
    }

    public HudCompass clearMarkers() {
        this.markers.clear();
        this.labels.clear();
        return this;
    }

    private static String label(float distance) {
        return distance < 0F ? "" : Math.round(distance) + "m";
    }

    /** The game's yaw (0 faces south, 90 west) as a compass heading. */
    public static float headingOfYaw(float yaw) {
        return wrap360(yaw + 180F);
    }

    /** Compass bearing from one block position to another, north being -Z and east +X as in the game. */
    public static float bearing(double fromX, double fromZ, double toX, double toZ) {
        return wrap360((float) Math.toDegrees(Math.atan2(toX - fromX, fromZ - toZ)));
    }

    /**
     * Pixels from the bar's centre to where {@code bearing} sits for a player facing {@code heading}, with
     * {@code fov} degrees over {@code width} pixels; right is positive. The angle takes the short way round.
     */
    public static float offset(float heading, float bearing, float fov, int width) {
        float delta = wrap360(bearing - heading + 180F) - 180F;
        return delta * width / fov;
    }

    private static float wrap360(float degrees) {
        float r = degrees % 360F;
        return r < 0F ? r + 360F : r;
    }

    @Override
    protected void draw(Draw d, Theme theme, int x, int y, float partial) {
        Palette p = theme.palette();
        int top = y + PIP + 1;
        theme.frame().panel(d, p, x, top, this.w, STRIP);
        int inner = this.w - 2 * PAD;
        int mid = x + this.w / 2;
        int left = x + PAD;
        int right = x + this.w - PAD;
        for (int deg = 0; deg < 360; deg += 15) {
            int px = mid + Math.round(offset(this.heading, deg, this.fov, inner));
            if (px < left || px >= right) {
                continue;
            }
            if (deg % 45 == 0) {
                String wind = WINDS[deg / 45];
                int tw = d.width(wind);
                int tx = px - tw / 2;
                if (tx >= left && tx + tw <= right) {
                    d.text(wind, tx, top + (STRIP - 8) / 2 + 1, deg == 0 ? p.bad() : deg % 90 == 0 ? p.text() : p.textSoft());
                }
            } else {
                d.fill(px, top + STRIP - 6, px + 1, top + STRIP - 3, p.textFaint());
            }
        }
        for (int row = 0; row < 3; row++) {
            d.fill(mid - 2 + row, top + 1 + row, mid + 3 - row, top + 2 + row, p.accent());
        }
        for (int i = 0; i < this.markers.size(); i++) {
            Marker m = this.markers.get(i);
            float off = offset(this.heading, m.bearing(), this.fov, inner);
            boolean edge = Math.abs(off) > inner / 2F - 3;
            int px = mid + Math.round(Math.max(-inner / 2F + 3, Math.min(inner / 2F - 4, off)));
            int color = edge ? Shapes.alpha(m.color(), 0x80) : m.color();
            diamond(d, px, y, color, p.shadow());
            String label = this.labels.get(i);
            if (!edge && !label.isEmpty()) {
                int tw = d.width(label);
                int tx = Math.max(x, Math.min(x + this.w - tw, px - tw / 2));
                d.text(label, tx + 1, top + STRIP + 2, 0xFF3F3F3F);
                d.text(label, tx, top + STRIP + 1, 0xFFFFFFFF);
            }
        }
    }

    private static void diamond(Draw d, int cx, int y, int color, int edge) {
        for (int row = 0; row < PIP; row++) {
            int half = row < 4 ? row : PIP - 1 - row;
            d.fill(cx - half - 1, y + row, cx + half + 2, y + row + 1, edge);
            if (half > 0) {
                d.fill(cx - half, y + row, cx + half + 1, y + row + 1, color);
            }
        }
    }
}
