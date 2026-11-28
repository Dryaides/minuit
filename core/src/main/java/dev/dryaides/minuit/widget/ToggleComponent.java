package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.internal.GlassFrame;
import dev.dryaides.minuit.internal.GlassPalette;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.FrameStyles;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Bounce;

import java.util.function.Consumer;

/** An on/off switch, with its label beside it. */
public class ToggleComponent extends BaseComponent {

    public static final int SWITCH = 22;

    private String label;
    private final Consumer<Boolean> onChange;
    private boolean value;
    private String caption;
    private float knob;
    private float flipFrom;
    private long flipAt = -1;

    public ToggleComponent(Box box, String label, boolean value, Consumer<Boolean> onChange) {
        super(box);
        this.label = label;
        this.value = value;
        this.onChange = onChange;
        this.knob = value ? 1 : 0;
    }

    public ToggleComponent active(boolean value) {
        super.active(value);
        return this;
    }

    @Override
    public ToggleComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    @Incubating
    public ToggleComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        return this;
    }

    /** Sets {@link #label}. */
    public ToggleComponent label(String label) {
        this.label = label;
        return this;
    }

    public String label() {
        return this.label;
    }

    /**
     * A second line under the label in the faint text colour, cut with "..." when too long; null removes it. The
     * switch stays beside the label line, so give the toggle a box of {@link #CAPTION_HEIGHT} or more.
     */
    @Incubating
    public ToggleComponent caption(String caption) {
        this.caption = caption == null || caption.isEmpty() ? null : caption;
        return this;
    }

    @Incubating
    public String caption() {
        return this.caption;
    }

    /** The box height a toggle with a {@link #caption} needs: the label line and the caption line. Incubating. */
    public static final int CAPTION_HEIGHT = 21;

    private int lineHeight() {
        return this.caption == null ? this.h : Math.min(this.h, 11);
    }

    private void drawCaption(Draw d, Palette p, int tx) {
        if (this.caption != null) {
            d.textFit(this.caption, tx, this.y + 12, this.x + this.w - tx, this.active() ? p.textFaint() : p.disabledText());
        }
    }

    /** Sets {@link #value} from code, as a write to the field does: {@code onChange} is not called. */
    public ToggleComponent value(boolean value) {
        this.value = value;
        return this;
    }

    public boolean value() {
        return this.value;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        Palette p = theme.palette();
        FrameStyle style = theme.frame();
        if (style.gameWidgets()) {
            this.knob = this.value ? 1 : 0;
            boolean lit = this.active() && this.hoverAnim >= 0.5F;
            int lh = lineHeight();
            int side = FrameStyle.checkboxSide(lh);
            style.checkbox(d, p, this.x, this.y + (lh - side) / 2, side, this.value, lit, this.active());
            int lx = this.x + side + 4;
            d.textShrink(this.label, lx, this.y + 1, this.x + this.w - lx, lh, 0.75F,
                    this.active() ? p.text() : p.disabledText());
            drawCaption(d, p, lx);
            return;
        }
        float target = this.value ? 1 : 0;
        long since = this.flipAt < 0 ? -1 : clock().getAsLong() - this.flipAt;
        if (since < 0) {
            this.flipFrom = target;
        }
        switch (since < 0 ? MotionStyle.NONE : motion()) {
            case NONE -> this.knob = target;
            case BOUNCY -> {
                int run = Math.round(Math.abs(target - this.flipFrom) * (SWITCH - 10));
                int moved = Bounce.knob(since, run);
                this.knob = this.flipFrom + Math.signum(target - this.flipFrom) * moved / (float) (SWITCH - 10);
            }
            default -> this.knob = glide(this.flipFrom, target, since);
        }
        int lh = lineHeight();
        int sy = this.y + (lh - 10) / 2;
        int kx = this.x + 1 + Math.round(this.knob * (SWITCH - 10));
        paintSwitch(d, theme, this.x, sy, SWITCH, 10, kx, sy + 1, this.value, this.hoverAnim, this.active());
        int tx = this.x + SWITCH + 4;
        d.textShrink(this.label, tx, this.y + 1, this.x + this.w - tx, lh, 0.75F,
                this.active() ? p.text() : p.disabledText());
        drawCaption(d, p, tx);
    }

    static float glide(float from, float to, long since) {
        float left = (float) Math.pow(0.65D, since / (1000D / 60D));
        return left < 0.002F ? to : to + (from - to) * left;
    }

    static void paintSwitch(Draw d, Theme theme, int x, int y, int w, int h, int knobX, int knobY,
                            boolean on, float hoverAnim, boolean active) {
        paintSwitch(d, theme, x, y, w, h, knobX, knobY, on, hoverAnim, active, 0);
    }

    static void paintSwitch(Draw d, Theme theme, int x, int y, int w, int h, int knobX, int knobY,
                            boolean on, float hoverAnim, boolean active, int accent) {
        Palette p = theme.palette();
        FrameStyle style = theme.frame();
        int track;
        if (!active) {
            track = p.disabled();
        } else {
            int off = Shapes.mix(p.track(), p.raisedHover(), on ? 0F : hoverAnim * 0.3F);
            if (accent != 0) {
                track = Shapes.mix(accent, p.raisedHover(), hoverAnim * 0.15F);
            } else if (on) {
                Palette m = GlassPalette.marks(p);
                track = Shapes.mix(m.primary(), m.primaryHover(), hoverAnim);
            } else {
                track = off;
            }
        }
        FrameStyle shape = style instanceof GlassFrame glass ? glass.base() : style;
        boolean bedrock = FrameStyles.isBedrock(shape);
        style.track(d, p, x, y, w, h, active ? track : bedrock ? p.disabled() : p.wellEdge());
        if (active && !on && accent == 0) {
            style.trackEdge(d, p, x, y, w, h, p.textFaint());
        }
        if (!active && !bedrock) {
            Shapes.rounded(d, x + 1, y + 1, w - 2, h - 2, (h - 2) / 2, track);
        }
        int knobFace = active ? 0xFFF7F7F7 : p.disabledText();
        style.toggleKnob(d, p, knobX, knobY, knobFace, active, active && hoverAnim >= 0.5F);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || !isOver(mx, my) || button != 0) {
            return false;
        }
        return activate();
    }

    /** The game's checkbox turns its outline white under the keyboard, as under the mouse. */
    @Override
    protected boolean drawFocus(Draw d, Theme theme) {
        FrameStyle style = theme.frame();
        if (!style.gameWidgets()) {
            return false;
        }
        int lh = lineHeight();
        int side = FrameStyle.checkboxSide(lh);
        style.checkbox(d, theme.palette(), this.x, this.y + (lh - side) / 2, side, this.value, true, this.active());
        return true;
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    @Override
    protected boolean activate() {
        if (!this.active()) {
            return false;
        }
        click();
        this.flipFrom = this.knob;
        this.flipAt = clock().getAsLong();
        this.value = !this.value;
        this.onChange.accept(this.value);
        return true;
    }
}
