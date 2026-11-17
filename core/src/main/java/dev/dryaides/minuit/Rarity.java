package dev.dryaides.minuit;

/**
 * How rare an item is, as a slot frame shows it: a tint from the theme and a count of corner pips, so a player who
 * cannot tell the colours apart still reads the level. {@link #COMMON} draws the plain slot.
 *
 * <pre>{@code
 * slot.rarity(Rarity.EPIC);                  // the palette's accent, three pips
 * grid.rarity(4, Rarity.LEGENDARY, 0xFFFF8A1F);  // a colour of your own, four pips
 * }</pre>
 */
@Incubating
public enum Rarity {
    /** Incubating. No tint and no pip. */
    COMMON(null, 0),
    /** Incubating. The palette's good colour, one pip. */
    UNCOMMON(Palette.Role.GOOD, 1),
    /** Incubating. The palette's link colour, two pips. */
    RARE(Palette.Role.LINK, 2),
    /** Incubating. The palette's accent, three pips. */
    EPIC(Palette.Role.ACCENT, 3),
    /** Incubating. The palette's warn colour, four pips. */
    LEGENDARY(Palette.Role.WARN, 4);

    private final Palette.Role role;
    private final int pips;

    Rarity(Palette.Role role, int pips) {
        this.role = role;
        this.pips = pips;
    }

    /** The palette role that tints the frame; null for {@link #COMMON}. */
    @Incubating
    public Palette.Role role() {
        return role;
    }

    /** Corner pips on the frame, from 0 for common to 4 for legendary, clockwise from the top left. */
    @Incubating
    public int pips() {
        return pips;
    }

    /**
     * The tint in {@code p}: {@code argb} when not 0 (a raw 0xRRGGBB is taken as opaque), else the role's colour;
     * 0 for {@link #COMMON} with no colour.
     */
    @Incubating
    public int color(Palette p, int argb) {
        if (argb != 0) {
            return (argb >>> 24) == 0 ? argb | 0xFF000000 : argb;
        }
        return role == null ? 0 : p.get(role);
    }
}
