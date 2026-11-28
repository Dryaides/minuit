package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * One member of a party, a pet or a boss in a small frame: a head, the name with an optional tag on the right
 * (a level, a distance), and thin bars under it (health, mana, hunger). Stack several for party frames, in a screen
 * or on the HUD through {@link HudWidget}.
 *
 * <pre>{@code
 * UnitFrameComponent ally = new UnitFrameComponent(new Box("ally", 0, 0, 96, 22), "Zuri")
 *         .skin(skins.of(uuid)).tag("12")
 *         .bar(0, health / maxHealth)                // the palette's bad colour
 *         .bar(1, mana / maxMana, 0xFF3FB6E8);       // a colour of your own
 * HudLayer.main().add(new HudWidget<>("mymod", "ally", HudAnchor.TOP_LEFT, ally));
 * }</pre>
 *
 * <p>The head is the player's face from a skin, a picture of your own, or else the name's initials on a tile. The bars
 * share the room under the name, 4 px each with a 1 px gap, 5 px when there is one, so a frame 22 px tall holds
 * two; bar 0 is drawn in the bad
 * colour, bar 1 in the accent and the others in good unless a colour is given. {@link #leader} draws a crown over
 * the head, {@link #selected} rings the frame in the accent, {@link #offline} veils it, and {@link #down} empties the
 * head's tile and the bars and turns the name faint. With {@link #onClick} it answers the mouse, Enter and Space.
 */
@Incubating
public class UnitFrameComponent extends BaseComponent {

    private static final int PAD = 2;
    private static final int GAP = 3;
    private static final int BAR_H = 4;
    private static final int BAR_GAP = 1;
    private static final int VEIL = 0xA0;
    private static final String[] CROWN = {"# # #", "#####", "#####"};

    private static final class Bar {
        float value;
        int color;
        final BarTrail trail;

        Bar(float value, int color) {
            this.value = value;
            this.color = color;
            this.trail = new BarTrail(value);
        }
    }

    private String name;
    private String tag = "";
    private AsyncImage skin;
    private IconArt picture;
    private final List<Bar> bars = new ArrayList<>();
    private boolean leader;
    private boolean selected;
    private boolean offline;
    private boolean down;
    private boolean lossTrail;
    private Runnable onClick;

    @Incubating
    public UnitFrameComponent(Box box, String name) {
        super(box);
        this.name = name == null ? "" : name;
    }

    @Incubating
    public UnitFrameComponent name(String name) {
        this.name = name == null ? "" : name;
        return this;
    }

    @Incubating
    public String name() {
        return name;
    }

    /** A short text right of the name, in the quieter ink: a level, a distance. Empty for none. */
    @Incubating
    public UnitFrameComponent tag(String tag) {
        this.tag = tag == null ? "" : tag;
        return this;
    }

    /** The player's face from a skin, as {@link PlayerHeadComponent} takes it. */
    @Incubating
    public UnitFrameComponent skin(AsyncImage skin) {
        this.skin = skin;
        this.picture = null;
        return this;
    }

    /** A picture in place of a face: a mob's item, a sprite. */
    @Incubating
    public UnitFrameComponent picture(IconArt picture) {
        this.picture = picture;
        this.skin = null;
        return this;
    }

    /** Bar {@code index} at {@code value} from 0 to 1, keeping its colour; bars up to it are added empty. */
    @Incubating
    public UnitFrameComponent bar(int index, float value) {
        if (index < 0) {
            return this;
        }
        while (bars.size() <= index) {
            bars.add(new Bar(0F, 0));
        }
        bars.get(index).value = Float.isFinite(value) ? Math.max(0F, Math.min(1F, value)) : 0F;
        return this;
    }

    /** Bar {@code index} at {@code value} in {@code argb}; 0 takes the bar's palette colour. */
    @Incubating
    public UnitFrameComponent bar(int index, float value, int argb) {
        bar(index, value);
        if (index >= 0) {
            bars.get(index).color = argb;
        }
        return this;
    }

    @Incubating
    public float bar(int index) {
        return index >= 0 && index < bars.size() ? bars.get(index).value : 0F;
    }

    @Incubating
    public int barCount() {
        return bars.size();
    }

    /**
     * Keeps the part a bar just lost in a paler shade, then drains it to the new value: {@link BarTrail#DELAY_MS}
     * ms held, {@link BarTrail#DRAIN_MS} ms draining. The player's motion setting "none" shows the new value at once.
     */
    @Incubating
    public UnitFrameComponent lossTrail(boolean on) {
        this.lossTrail = on;
        return this;
    }

    /** A crown over the head. */
    @Incubating
    public UnitFrameComponent leader(boolean leader) {
        this.leader = leader;
        return this;
    }

    /** Ringed in the accent: the member the player targets. */
    @Incubating
    public UnitFrameComponent selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    /** Veiled: away from the game or out of range. */
    @Incubating
    public UnitFrameComponent offline(boolean offline) {
        this.offline = offline;
        return this;
    }

    /** Fallen: an empty tile for the head, empty bars and a faint name. */
    @Incubating
    public UnitFrameComponent down(boolean down) {
        this.down = down;
        return this;
    }

    /** Called on a click, Enter or Space: target this member. Null keeps the frame still. */
    @Incubating
    public UnitFrameComponent onClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    public UnitFrameComponent active(boolean active) {
        super.active(active);
        return this;
    }

    @Override
    public UnitFrameComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    int headSide() {
        return Math.max(8, h - 2 * PAD);
    }

    static int barTop(int top, int index, int count) {
        return top + index * ((count == 1 ? BAR_H + 1 : BAR_H) + BAR_GAP);
    }

    private int barColor(Palette p, int index) {
        int own = bars.get(index).color;
        if (own != 0) {
            return own;
        }
        return switch (index) {
            case 0 -> p.bad();
            case 1 -> p.accent();
            default -> p.good();
        };
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        FrameStyle frame = theme.frame();
        boolean live = active() && !offline;
        boolean lit = onClick != null && active() && (hovered || keyboardOn());
        if (lit) {
            frame.row(d, p, x, y, w, h, RowLook.tint(p, 1F));
        }
        if (selected) {
            frame.plate(d, p, x, y, w, h, 0, p.accent());
        }

        int side = headSide();
        int hx = x + PAD;
        int hy = y + (h - side) / 2;
        if (down) {
            frame.plate(d, p, hx, hy, side, side, FormLook.disabledFace(p), 0);
        } else if (picture != null) {
            frame.well(d, p, hx, hy, side, side, false);
            ItemArt.fit(d, p, picture, hx + 1, hy + 1, side - 2, p.text(), live);
        } else {
            AvatarComponent.paint(d, theme, AvatarComponent.initialsOf(name), AvatarComponent.faceOf(p, name), skin,
                    live, hx, hy, side);
        }
        if (leader) {
            int cx = hx + (side - CROWN[0].length()) / 2;
            int cy = hy - 2;
            for (int r = 0; r < CROWN.length; r++) {
                for (int c = 0; c < CROWN[r].length(); c++) {
                    if (CROWN[r].charAt(c) == '#') {
                        d.fill(cx + c, cy + r, cx + c + 1, cy + r + 1, p.warn());
                    }
                }
            }
        }

        int left = hx + side + GAP;
        int right = x + w - PAD;
        int nameInk = !active() || down ? p.textFaint() : p.text();
        int textY = y + PAD;
        int room = right - left;
        if (!tag.isEmpty()) {
            String shownTag = d.ellipsize(tag, Math.max(0, room / 2));
            int tw = d.width(shownTag);
            d.text(shownTag, right - tw + 1, textY, p.textFaint());
            room -= tw + GAP;
        }
        d.text(d.ellipsize(name, Math.max(0, room)), left, textY, nameInk);

        int barsTop = textY + RowLook.FONT_H + 1;
        int count = bars.size();
        long now = clock().getAsLong();
        MotionStyle motion = motion();
        for (int i = 0; i < count; i++) {
            Bar bar = bars.get(i);
            float value = down ? 0F : bar.value;
            bar.trail.set(value, now, lossTrail ? motion : MotionStyle.NONE);
            int by = barTop(barsTop, i, count);
            int bh = count == 1 ? BAR_H + 1 : BAR_H;
            if (by + bh > y + h) {
                break;
            }
            int color = barColor(p, i);
            frame.bar(d, p, left, by, Math.max(0, right - left), bh, value, color,
                    bar.trail.at(now, lossTrail ? motion : MotionStyle.NONE), BarTrail.shade(p, color));
        }
        if (offline || !active()) {
            d.fill(x, y, x + w, y + h, Shapes.alpha(FormLook.surface(p), VEIL));
        }
    }

    boolean clickable() {
        return onClick != null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (onClick == null || !visible() || !active() || button != 0 || !isOver(mx, my)) {
            return false;
        }
        BaseComponent.click();
        onClick.run();
        return true;
    }

    @Override
    protected boolean navigable() {
        return onClick != null && active();
    }

    @Override
    protected boolean activate() {
        if (onClick == null || !active()) {
            return false;
        }
        BaseComponent.click();
        onClick.run();
        return true;
    }
}
