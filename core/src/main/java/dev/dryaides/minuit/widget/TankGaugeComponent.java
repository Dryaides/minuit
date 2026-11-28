package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.AmountFormat;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * A vertical gauge for a tank or an energy buffer: it fills from the bottom to {@code amount} out of
 * {@code capacity}, with a tick every {@link #ticks(long)} units on the left edge. The fill is a flat colour,
 * optionally striped (energy) or a game sprite tiled and tinted (a fluid). The tooltip gives the exact
 * amounts through {@link AmountFormat}.
 *
 * <pre>{@code
 * add(new TankGaugeComponent(at(new Box("tank", 10, 10, 18, 52)), 8_000, AmountFormat.MB)
 *         .name("Molten Iron").fill(0xFFE8782A).ticks(1_000).amount(3_250));
 * add(new TankGaugeComponent(at(new Box("fe", 40, 10, 18, 52)), 100_000, AmountFormat.FE)
 *         .fill(0xFFD83A24).striped().amount(60_000));
 * }</pre>
 */
@Incubating
public class TankGaugeComponent extends BaseComponent {

    private static final int TICK_LEN = 3;

    private final long capacity;
    private final String unit;
    private long amount;
    private long tickEvery;
    private int fill;
    private boolean striped;
    private SpriteIcon sprite;
    private String name = "";

    public TankGaugeComponent(Box box, long capacity, String unit) {
        super(box);
        this.capacity = Math.max(1, capacity);
        this.unit = unit == null ? "" : unit;
    }

    /** The content in units, kept between 0 and the capacity. */
    public TankGaugeComponent amount(long amount) {
        this.amount = Math.max(0, Math.min(this.capacity, amount));
        return this;
    }

    /** The fill colour; the theme's accent while unset. */
    public TankGaugeComponent fill(int argb) {
        this.fill = argb;
        return this;
    }

    /** Dark stripes over the fill, the energy look. */
    public TankGaugeComponent striped() {
        this.striped = true;
        return this;
    }

    /** Tiles a game sprite (an atlas fluid texture) in the fill, tinted by {@link #fill(int)} when that is set. */
    public TankGaugeComponent sprite(SpriteIcon sprite) {
        this.sprite = sprite;
        return this;
    }

    /** A tick every {@code units} units, 0 for none. */
    public TankGaugeComponent ticks(long units) {
        this.tickEvery = Math.max(0, units);
        return this;
    }

    /** The first tooltip line, such as the fluid's name. */
    public TankGaugeComponent name(String name) {
        this.name = name == null ? "" : name;
        return this;
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        if (!this.name.isEmpty()) {
            lines.add(this.name);
        }
        lines.add(AmountFormat.exact(this.amount, this.capacity, this.unit));
        return lines;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        theme.frame().well(d, p, this.x, this.y, this.w, this.h, false);
        int ix = this.x + 1;
        int iy = this.y + 1;
        int iw = this.w - 2;
        int ih = this.h - 2;
        int rows = scaled(this.amount, ih);
        if (rows > 0) {
            int top = iy + ih - rows;
            int color = this.fill != 0 ? this.fill : p.accent();
            if (this.sprite != null) {
                d.scissor(ix, top, ix + iw, iy + ih);
                for (int ty = iy + ih - 16; ty > top - 16; ty -= 16) {
                    for (int tx = ix; tx < ix + iw; tx += 16) {
                        d.spriteTinted(this.sprite.atlas(), this.sprite.sprite(), tx, ty, 16, 16,
                                this.fill != 0 ? color : 0xFFFFFFFF);
                    }
                }
                d.endScissor();
            } else {
                d.fill(ix, top, ix + iw, iy + ih, color);
                if (this.striped) {
                    for (int sy = iy + ih - 2; sy >= top; sy -= 3) {
                        d.fill(ix, sy, ix + iw, sy + 1, 0x40000000);
                    }
                }
            }
        }
        if (this.tickEvery > 0) {
            long step = Math.max(this.tickEvery, (this.capacity + Math.max(1, ih) - 1) / Math.max(1, ih));
            for (long t = step; t < this.capacity; t += step) {
                int ty = iy + ih - scaled(t, ih);
                d.fill(ix, ty, ix + TICK_LEN, ty + 1, p.textSoft());
            }
        }
    }

    /** {@code v / capacity} of {@code px}, in double so a capacity near Long.MAX_VALUE does not overflow. */
    private int scaled(long v, int px) {
        return (int) Math.min(px, (long) ((double) v * px / (double) this.capacity));
    }
}
