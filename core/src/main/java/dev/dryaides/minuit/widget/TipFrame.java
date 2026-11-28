package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Palette;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * The frame a {@link Tip} wears, picked per item: a colour (a palette role or a colour of its own), the looks drawn
 * in it ({@link Tip.Decor}), a name a pack may later give art for, and a light that sweeps the frame once when the
 * tip shows. Drawn from the family's own parts ({@link FrameStyle#panelEdge}, {@link FrameStyle#ringAround},
 * {@link FrameStyle#plate}) in a family frame, from plain fills in the game's own box.
 * <pre>{@code
 * Tip.card().frame(TipFrame.rarity(Rarity.RARE))
 * Tip.card().frame(TipFrame.of(0xFFAA00).named("relic").looks(Tip.Decor.BORDER, Tip.Decor.GLOW).shine(true))
 * }</pre>
 */
@Incubating
public final class TipFrame {
    private static final TipFrame PLAIN = new TipFrame(null, 0, null, Set.of(), false);

    private final Palette.Role role;
    private final int rgb;
    private final String name;
    private final Set<Tip.Decor> looks;
    private final boolean shine;

    private TipFrame(Palette.Role role, int rgb, String name, Set<Tip.Decor> looks, boolean shine) {
        this.role = role;
        this.rgb = rgb;
        this.name = name;
        this.looks = looks;
        this.shine = shine;
    }

    /** A {@link Tip.Decor#BORDER} in {@code role}'s colour, kept readable on the face. */
    @Incubating
    public static TipFrame of(Palette.Role role) {
        return new TipFrame(Objects.requireNonNull(role, "role"), 0, null, Set.of(Tip.Decor.BORDER), false);
    }

    /** A {@link Tip.Decor#BORDER} in a colour of its own, 0xRRGGBB. */
    @Incubating
    public static TipFrame of(int rgb) {
        return new TipFrame(null, rgb & 0xFFFFFF, null, Set.of(Tip.Decor.BORDER), false);
    }

    /**
     * A border in {@code rarity}'s fixed colour ({@link Rarity#hue()}), the same in every theme, so two rarities
     * never share a colour. The corner squares are off; {@link #looks} with {@link Tip.Decor#CORNERS} turns them on.
     */
    @Incubating
    public static TipFrame rarity(Rarity rarity) {
        int hue = Objects.requireNonNull(rarity, "rarity").hue();
        return new TipFrame(null, hue, null, Set.of(Tip.Decor.BORDER), false);
    }

    /** The frame with no colour and no look: the popup alone. */
    @Incubating
    public static TipFrame plain() {
        return PLAIN;
    }

    /**
     * A name a resource pack can give frame art for later; with no art for it, as today, the colour frame draws.
     * Null for none.
     */
    @Incubating
    public TipFrame named(String name) {
        return new TipFrame(this.role, this.rgb, name == null || name.isEmpty() ? null : name, this.looks, this.shine);
    }

    /** The looks drawn in the frame's colour, in place of the ones it had. */
    @Incubating
    public TipFrame looks(Tip.Decor... looks) {
        EnumSet<Tip.Decor> set = EnumSet.noneOf(Tip.Decor.class);
        for (Tip.Decor look : looks) {
            set.add(Objects.requireNonNull(look, "look"));
        }
        return new TipFrame(this.role, this.rgb, this.name, Set.copyOf(set), this.shine);
    }

    /**
     * A light that sweeps the frame once when the tip shows: along the top and bottom edges left to right, then
     * down the sides. None when the player's motion setting is off or reduced.
     */
    @Incubating
    public TipFrame shine(boolean on) {
        return new TipFrame(this.role, this.rgb, this.name, this.looks, on);
    }

    /** The colour's role; null when {@link #rgb} gives it. */
    @Incubating
    public Palette.Role role() {
        return this.role;
    }

    /** The colour as 0xRRGGBB when {@link #role} is null. */
    @Incubating
    public int rgb() {
        return this.rgb;
    }

    @Incubating
    public String name() {
        return this.name;
    }

    @Incubating
    public Set<Tip.Decor> looks() {
        return this.looks;
    }

    @Incubating
    public boolean shines() {
        return this.shine;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TipFrame f && this.role == f.role && this.rgb == f.rgb && Objects.equals(this.name, f.name)
            && this.looks.equals(f.looks) && this.shine == f.shine;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.role, this.rgb, this.name, this.looks, this.shine);
    }
}
