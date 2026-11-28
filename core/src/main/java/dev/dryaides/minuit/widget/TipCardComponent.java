package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.HeldKeys;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Theme;

/**
 * A tip card that stays in place instead of following the mouse: the detail of the chosen item beside an inventory,
 * a perk's card in a skill screen, the reward a quest gives. It draws any {@link Tip} with the same frame, header,
 * badge, rules, rows and key hints as the floating tip, so a mod builds the card once and shows it either way.
 *
 * <pre>{@code
 * TipCardComponent detail = add(new TipCardComponent(at(new Box("detail", 8, 30, 120, 0)),
 *         Tip.card().icon(ItemView.of("minecraft:iron_sword")).title("Iron Sword").badge("Common")
 *                 .row(Span.of("Damage", Palette.Role.TEXT_SOFT), Span.of("6", Palette.Role.TEXT))
 *                 .width(120 - 2 * TipCardComponent.PAD).build()));
 * detail.tip(Tip.item(selected)); // the game's own tooltip lines, held in place
 * }</pre>
 *
 * <p>The card takes the tip's size: {@code w} and {@code h} follow it, from the box's top left; give the tip a
 * {@link Tip.Builder#width} of the room less twice {@link #PAD}. A null or empty tip draws nothing. It only shows.
 */
@Incubating
public class TipCardComponent extends BaseComponent {

    /**
     * The frame's padding around the tip's parts on each side: one pixel more than a hover tooltip's, since a card
     * that stays on screen is read longer and its text should not sit against the frame.
     */
    public static final int PAD = ItemTipLook.PAD + 1;

    private Tip tip;
    private TipLayout layout;
    private int padding = PAD;

    @Incubating
    public TipCardComponent(Box box, Tip tip) {
        super(box);
        this.tip = tip;
    }

    @Incubating
    public TipCardComponent tip(Tip tip) {
        this.tip = tip;
        this.layout = null;
        return this;
    }

    /**
     * The room between the frame and the tip's parts on each side, {@link #PAD} by default. Never under a hover
     * tooltip's own padding, which the frame's edge needs.
     */
    @Incubating
    public TipCardComponent padding(int px) {
        this.padding = Math.max(ItemTipLook.PAD, px);
        return this;
    }

    @Incubating
    public int padding() {
        return padding;
    }

    @Incubating
    public Tip tip() {
        return tip;
    }

    @Override
    public TipCardComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (tip == null || tip.isEmpty()) {
            return;
        }
        HeldKeys keys = tip.hasHeld() ? heldKeys() : null;
        boolean held = keys != null && keys.shift();
        if (layout == null || tip.hasGameContent() || !layout.matches(tip, theme, d.pixelScale(), held)) {
            TipLayout old = layout;
            layout = TipLayout.of(d, tip, theme, held);
            layout.keepShine(old);
        }
        w = layout.w + 2 * padding;
        h = layout.h + 2 * padding;
        layout.draw(d, x, y, padding - ItemTipLook.PAD);
    }
}
