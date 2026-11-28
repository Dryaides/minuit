package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Redraw;
import java.util.ArrayList;
import java.util.List;

/**
 * One line of a settings page: a title over a one-line description, a control, and a reset glyph.
 *
 * <pre>{@code
 * add(new SettingRowComponent(new Box("row", 10, 10, 352, 28), "Sound", "Plays a click on every button",
 *         new ToggleComponent(new Box("t", 0, 0, ToggleComponent.SWITCH, 12), "", true, v -> { })));
 * }</pre>
 *
 * <p>The row lays out the control it is given and draws it; the control keeps its own state and callbacks, so the
 * row knows nothing about where the value is stored. The three {@link Shape}s:
 * <ul>
 *   <li>{@link Shape#INLINE}: text on the left, the control on the right at its own width (at most 55 % of the row,
 *       so the text always keeps a column).</li>
 *   <li>{@link Shape#STACKED}: text on top, the control under it at the full row width, for a control that does not
 *       fit beside the text (a card grid, a long slider).</li>
 *   <li>{@link Shape#HEADER}: no control; a title, an optional description and a rule under them, to start a group.</li>
 * </ul>
 *
 * <p>The title is one line. The description is one line cut with "..." to its column, and the full text shows as a
 * tip while the pointer is on the text. The reset glyph shows while {@link #changed} is true and an
 * {@link #onReset} was given; its slot is reserved whenever a reset exists, so the control does not jump when the
 * glyph appears. A row whose {@code active} is false greys its text and its control. {@link #flash()} rings the
 * row for about a second, to show where a search result landed.
 */
public class SettingRowComponent extends BaseComponent implements dev.dryaides.minuit.internal.Inspector.Host {

    /** How the control sits against the text. */
    public enum Shape { INLINE, STACKED, HEADER }

    /** The height of a title over a description. */
    public static final int TEXT_BLOCK = 19;
    /** The most lines a description wraps to; past them it is cut with "..." and shown whole in a tooltip. Incubating. */
    public static final int DESCRIPTION_LINES = 2;
    private static final int LINE_STEP = 10;
    /** The reset glyph is this wide and tall. */
    public static final int RESET = 16;
    /** How long {@link #flash()} stays visible, in milliseconds. */
    public static final long FLASH_MS = 1000;

    private static final int PAD = 4;
    private static final int GAP = 6;
    private static final int RULE_ALPHA = 0xB0;
    private static final float CONTROL_SHARE = 0.55F;
    int keepText = -1;

    private String title;
    private String description;
    private java.util.function.Supplier<String> titleFrom;
    private java.util.function.Supplier<String> descriptionFrom;
    private String details = "";
    java.util.function.Supplier<String> descriptionTip = () -> "";
    private java.util.function.Supplier<String> detailsFrom;
    private final BaseComponent control;
    private final ButtonComponent reset;
    private Shape shape = Shape.INLINE;
    private Runnable onReset;
    private boolean slotReserved;
    private boolean changed;
    private long flashAt = -1;
    private boolean descriptionCut;
    private boolean controlSilenced;
    private java.util.function.Supplier<AsyncImage> picture;
    private String pictureLetter = "";
    int roomGap;
    int roomW;
    int roomH;

    void textFrom(java.util.function.Supplier<String> title, java.util.function.Supplier<String> description) {
        this.titleFrom = title;
        this.descriptionFrom = description;
    }

    private static String textOf(java.util.function.Supplier<String> from) {
        String text = from.get();
        return text == null ? "" : text;
    }

    public SettingRowComponent(Box box, String title, String description, BaseComponent control) {
        super(box);
        this.title = title == null ? "" : title;
        this.description = description == null ? "" : description;
        this.control = control;
        this.reset = ButtonComponent.small(new Box("reset", box.x(), box.y(), RESET, RESET), "", this::resetClicked)
                .style(ButtonComponent.Style.GHOST).icon(Icon.REFRESH);
        this.reset.tooltip("Reset to default");
    }

    /** INLINE by default. */
    public SettingRowComponent shape(Shape shape) {
        this.shape = shape == null ? Shape.INLINE : shape;
        return this;
    }

    public Shape shape() {
        return this.shape;
    }

    /** Shows the reset glyph while {@link #changed} is true; a click runs {@code reset}. Null removes it. */
    public SettingRowComponent onReset(Runnable reset) {
        this.onReset = reset;
        return this;
    }

    BaseComponent control() {
        return this.control;
    }

    @Internal
    @Override
    public void inspect(dev.dryaides.minuit.internal.Inspector.Walk walk) {
        if (this.control != null) {
            walk.inside(java.util.List.of(this.control));
        }
        walk.inside(java.util.List.of(this.reset));
    }

    @Override
    boolean peekRow(BaseComponent source) {
        return this == source || this.control == source;
    }

    /** Keeps the reset glyph's column empty on a row with no reset, so its control lines up with the resettable rows'. */
    @Incubating
    public SettingRowComponent reserveResetSlot(boolean reserved) {
        this.slotReserved = reserved;
        return this;
    }

    /** True while the value differs from its default; the caller updates it after every change and every reset. */
    public SettingRowComponent changed(boolean changed) {
        this.changed = changed;
        return this;
    }

    public boolean changed() {
        return this.changed;
    }

    /** The tip of the reset glyph, "Reset to default" unless set. */
    public SettingRowComponent resetTip(String text) {
        this.reset.tooltip(text);
        return this;
    }

    /**
     * A longer text shown whole in the hover tooltip of the row's text column, under the full description when that
     * is cut. Empty or null: no details. Incubating.
     */
    @Incubating
    public SettingRowComponent details(String text) {
        this.details = text == null ? "" : text;
        return this;
    }

    /**
     * A {@link #PICTURE} px square before the title: {@code image} once it is ready, else a tile with {@code letter}
     * (a mod's icon, its initial while the icon loads or when it has none). Incubating.
     */
    @Incubating
    public SettingRowComponent picture(java.util.function.Supplier<AsyncImage> image, String letter) {
        this.picture = image;
        this.pictureLetter = letter == null ? "" : letter;
        return this;
    }

    /** The side of a row's {@link #picture}, and the room it takes before the text: it plus the gap. */
    public static final int PICTURE = 16;

    boolean pictureSlot;

    private int lead() {
        return this.picture == null && !this.pictureSlot || this.shape == Shape.HEADER ? 0 : PICTURE + GAP;
    }

    /** As {@link #details(String)}, read again each time the tooltip is asked for; null or empty from the supplier shows none. */
    @Incubating
    public SettingRowComponent detailsFrom(java.util.function.Supplier<String> text) {
        this.detailsFrom = text;
        return this;
    }

    private void readDetails() {
        if (this.detailsFrom != null) {
            String now = this.detailsFrom.get();
            this.details = now == null ? "" : now;
        }
    }

    /** Rings the row for {@link #FLASH_MS}. */
    public void flash() {
        this.flashAt = clock().getAsLong();
        Redraw.ask();
    }

    /** The height a row of this shape needs, so a panel can size its scroll content before it builds widgets. */
    public static int heightFor(Shape shape, boolean described, int controlHeight) {
        int text = described ? TEXT_BLOCK : 8;
        return switch (shape) {
            case HEADER -> text + 2 * PAD + 3;
            case STACKED -> text + GAP + Math.max(0, controlHeight) + 2 * PAD;
            case INLINE -> Math.max(text, Math.max(RESET, controlHeight)) + 2 * PAD;
        };
    }

    /**
     * The height a row of this shape needs for {@code description} wrapped in a text column {@code textWidth} wide
     * (see {@link #textWidth(Shape, int, int, boolean)}), up to {@link #DESCRIPTION_LINES} lines. A row given this
     * height wraps its description; a row given the one-line {@link #heightFor(Shape, boolean, int)} cuts it.
     */
    @Incubating
    public static int heightFor(Shape shape, String description, int textWidth, int controlHeight) {
        return heightForText(shape, textBlock(lines(description, textWidth)), controlHeight);
    }

    /**
     * The width of the text column of a row {@code rowWidth} wide whose inline control is {@code controlWidth} wide
     * (0 for none), with room kept for the reset glyph when {@code resettable}.
     */
    @Incubating
    public static int textWidth(Shape shape, int rowWidth, int controlWidth, boolean resettable) {
        int slot = resettable && shape != Shape.HEADER ? RESET + GAP : 0;
        if (shape == Shape.INLINE && controlWidth > 0) {
            return Math.max(1, rowWidth - slot - Math.min(controlWidth, (int) (rowWidth * CONTROL_SHARE)) - GAP);
        }
        return Math.max(1, rowWidth - slot);
    }

    static int lines(String description, int width) {
        if (description == null || description.isEmpty()) {
            return 0;
        }
        return Math.max(1, Math.min(DESCRIPTION_LINES, TextMeasure.wrapAll(description, Math.max(1, width)).size()));
    }

    private static int textBlock(int lines) {
        return lines == 0 ? 8 : TEXT_BLOCK + (lines - 1) * LINE_STEP;
    }

    private static int heightForText(Shape shape, int text, int controlHeight) {
        return switch (shape) {
            case HEADER -> text + 2 * PAD + 3;
            case STACKED -> text + GAP + Math.max(0, controlHeight) + 2 * PAD;
            case INLINE -> Math.max(text, Math.max(RESET, controlHeight)) + 2 * PAD;
        };
    }

    private int shownLines() {
        int lines = lines(this.description, textWidth());
        int controlH = controlLive() ? this.control.h : 0;
        while (lines > 1 && this.h < heightForText(this.shape, textBlock(lines), controlH)) {
            lines--;
        }
        return lines;
    }

    /**
     * The height of a row with no title and no description, its control under nothing: a cycler that draws its own
     * title, or a full-width block.
     */
    public static int heightBare(int controlHeight) {
        return Math.max(RESET, Math.max(0, controlHeight)) + 2 * PAD;
    }

    private boolean bare() {
        return this.title.isEmpty() && this.description.isEmpty();
    }

    private boolean resetShown() {
        return this.onReset != null && this.changed && this.shape != Shape.HEADER;
    }

    private int resetSlot() {
        return (this.onReset != null || this.slotReserved) && this.shape != Shape.HEADER ? RESET + GAP : 0;
    }

    private void resetClicked() {
        if (this.onReset != null) {
            this.onReset.run();
        }
    }

    int textWidth() {
        int slot = resetSlot();
        if (this.shape == Shape.INLINE && this.control != null) {
            return Math.max(1, this.w - slot - controlWidth() - GAP - lead());
        }
        return Math.max(1, this.w - slot - lead());
    }

    private int controlWidth() {
        if (this.keepText >= 0) {
            return Math.min(this.control.w, Math.max(1, this.w - resetSlot() - GAP - this.keepText));
        }
        return Math.min(this.control.w, (int) (this.w * CONTROL_SHARE));
    }

    private void place() {
        int textH = textBlock(shownLines());
        if (this.control != null) {
            boolean wasOff = this.controlSilenced;
            if (!this.active() && this.control.active()) {
                this.control.active(false);
                this.controlSilenced = true;
            } else if (this.active() && wasOff) {
                this.control.active(true);
                this.controlSilenced = false;
            }
            this.control.visible(this.shape != Shape.HEADER);
            if (this.shape == Shape.INLINE) {
                this.control.w = controlWidth();
                this.control.x = this.x + this.w - resetSlot() - this.control.w;
                this.control.y = this.y + (this.h - this.control.h) / 2;
            } else if (this.shape == Shape.STACKED && bare()) {
                this.control.w = Math.max(1, this.w - resetSlot());
                this.control.x = this.x;
                this.control.y = this.y + PAD;
            } else if (this.shape == Shape.STACKED) {
                this.control.w = Math.max(1, this.w);
                this.control.x = this.x;
                this.control.y = this.y + PAD + textH + GAP;
            }
            this.control.focused(this.focused() && controlLive());
        }
        this.reset.x = this.x + this.w - RESET;
        this.reset.y = this.shape == Shape.STACKED && !bare()
                ? this.y + PAD + (textH - RESET) / 2
                : this.y + (this.h - RESET) / 2;
        this.reset.active(this.active());
        this.reset.visible(resetShown());
    }

    private boolean controlLive() {
        return this.control != null && this.shape != Shape.HEADER;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        if (this.titleFrom != null) {
            this.title = textOf(this.titleFrom);
            this.description = textOf(this.descriptionFrom);
        }
        place();
        Palette p = theme.palette();
        boolean described = !this.description.isEmpty();
        int column = textWidth();
        int lines = shownLines();
        int textH = textBlock(lines);
        int ty = this.shape == Shape.STACKED ? this.y + PAD
                : this.shape == Shape.HEADER ? this.y + PAD
                : this.y + (this.h - textH) / 2;
        int titleInk = this.active() ? p.text() : p.disabledText();
        int tx = this.x + lead();
        if (lead() > 0 && this.picture != null) {
            drawPicture(d, p, this.x, this.y + (this.h - PICTURE) / 2);
        }
        TitleFont titleFont = this.shape == Shape.HEADER ? theme.frame().titleFont() : null;
        if (titleFont != null && titleFont.width(this.title) <= column) {
            titleFont.draw(d, this.title, tx, ty + 8 - titleFont.capHeight() + 1, titleInk);
        } else {
            d.textFit(this.title, tx, ty, column, titleInk);
        }
        if (this.active() && this.control instanceof SliderComponent
                && ((SliderComponent) this.control).marksChanged() && ((SliderComponent) this.control).changed()) {
            d.fill(tx - 4, ty + 3, tx - 2, ty + 5, p.accent());
        }
        this.descriptionCut = false;
        if (described && lines > 1) {
            int ink = this.active() ? p.textSoft() : p.disabledText();
            List<String> wrapped = TextMeasure.wrapAll(this.description, column);
            d.text(wrapped.get(0), tx, ty + 11, ink);
            String rest = String.join(" ", wrapped.subList(1, wrapped.size()));
            this.descriptionCut = wrapped.size() > lines || d.width(rest) > column;
            d.textFit(rest, tx, ty + 11 + LINE_STEP, column, ink);
        } else if (described) {
            this.descriptionCut = d.width(this.description) > column;
            d.textFit(this.description, tx, ty + 11, column, this.active() ? p.textSoft() : p.disabledText());
        }
        if (this.shape == Shape.HEADER) {
            int rule = Shapes.alpha(this.active() ? p.textFaint() : p.disabled(), RULE_ALPHA);
            d.fill(this.x, this.y + this.h - 1, this.x + this.w, this.y + this.h, rule);
        }
        if (controlLive()) {
            this.control.draw(d, theme, mx, my, this.delta);
        }
        if (resetShown()) {
            this.reset.draw(d, theme, mx, my, this.delta);
        }
        drawFlash(d, p);
    }

    private void drawPicture(Draw d, Palette p, int px, int py) {
        AsyncImage image = this.picture.get();
        if (image != null && image.state() == AsyncImage.State.READY) {
            AsyncImage.draw(d, p, image, px, py, PICTURE, PICTURE);
            return;
        }
        d.fill(px, py, px + PICTURE, py + PICTURE, p.well());
        Shapes.ring(d, px, py, PICTURE, PICTURE, 0, p.wellEdge());
        if (!this.pictureLetter.isEmpty()) {
            d.text(this.pictureLetter, px + (PICTURE - d.width(this.pictureLetter)) / 2 + 1, py + 4,
                    this.active() ? p.textSoft() : p.disabledText());
        }
    }

    private void drawFlash(Draw d, Palette p) {
        if (this.flashAt < 0) {
            return;
        }
        long age = clock().getAsLong() - this.flashAt;
        if (age < 0 || age >= FLASH_MS) {
            this.flashAt = -1;
            return;
        }
        float left = reducedMotion() ? 1F : 1F - (float) age / FLASH_MS;
        Shapes.rounded(d, this.x - 2, this.y - 1, this.w + 4, this.h + 2, 3,
                Shapes.alpha(p.accent(), (int) (0x28 * left)));
        Shapes.ring(d, this.x - 2, this.y - 1, this.w + 4, this.h + 2, 3,
                Shapes.alpha(p.accent(), (int) (0xE0 * left)));
        Redraw.ask();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active()) {
            return false;
        }
        place();
        if (resetShown() && this.reset.mouseClicked(mx, my, button)) {
            return true;
        }
        return controlLive() && this.control.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        place();
        this.reset.mouseReleased(mx, my, button);
        return controlLive() && this.control.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        place();
        return this.active() && controlLive() && this.control.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        place();
        return this.active() && controlLive() && this.control.isOver(mx, my) && this.control.mouseScrolled(mx, my, amount);
    }

    @Override
    protected boolean takesFocus() {
        return controlLive() && this.active() && this.control.takesFocus();
    }

    @Override
    protected boolean passesKeys() {
        return controlLive() && this.control.passesKeys();
    }

    @Override
    protected boolean capturesKeys() {
        place();
        return this.focused() && controlLive() && this.control.capturesKeys();
    }

    @Override
    public boolean keyCaptured(KeyPress key) {
        place();
        return this.focused() && controlLive() && this.control.keyCaptured(key);
    }

    @Override
    public boolean keyReleasedCaptured(KeyPress key) {
        place();
        return this.focused() && controlLive() && this.control.keyReleasedCaptured(key);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        place();
        return this.focused() && this.active() && controlLive() && this.control.keyPressed(key, shift);
    }

    @Override
    public boolean charTyped(int codepoint) {
        place();
        return this.focused() && this.active() && controlLive() && this.control.charTyped(codepoint);
    }

    @Override
    public void tick() {
        if (controlLive()) {
            this.control.tick();
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        place();
        if (resetShown() && this.reset.isOver(mx, my)) {
            return this.reset.tooltipAt(mx, my);
        }
        if (controlLive() && this.control.isOver(mx, my)) {
            List<String> own = this.control.tooltipAt(mx, my);
            if (own != null) {
                return own;
            }
        }
        boolean overText = isOver(mx, my) && !(controlLive() && this.control.isOver(mx, my));
        readDetails();
        String described = this.descriptionTip.get();
        boolean overColumn = overText && mx < this.x + lead() + textWidth();
        boolean overDetails = !this.details.isEmpty() && overColumn;
        boolean overTip = described != null && !described.isEmpty() && overColumn;
        if ((this.descriptionCut && overText) || overDetails || overTip) {
            List<String> lines = new ArrayList<>();
            if (this.descriptionCut) {
                lines.add(this.description);
            }
            if (overTip) {
                lines.add(described);
            }
            if (overDetails) {
                lines.add(this.details);
            }
            return lines;
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public Box tooltipAvoids(double mx, double my) {
        if (!isOver(mx, my) || controlLive() && this.control.isOver(mx, my)) {
            return null;
        }
        readDetails();
        String described = this.descriptionTip.get();
        boolean overDetails = (!this.details.isEmpty() || described != null && !described.isEmpty())
                && mx < this.x + lead() + textWidth();
        return this.descriptionCut || overDetails ? new Box("row", this.x, this.y, this.w, this.h) : null;
    }

    @Override
    public Box tooltipRoom(double mx, double my) {
        return this.roomW > 0 && tooltipAvoids(mx, my) != null
                ? new Box("room", this.x + this.w + this.roomGap, this.y, this.roomW, this.roomH) : null;
    }

    @Override
    public Tip tipAt(double mx, double my) {
        place();
        if (controlLive() && !(resetShown() && this.reset.isOver(mx, my)) && this.control.isOver(mx, my)) {
            Tip own = this.control.tipAt(mx, my);
            if (own != null) {
                return own;
            }
        }
        return super.tipAt(mx, my);
    }

    @Override
    public List<BaseComponent> stops() {
        if (!this.active()) {
            return List.of();
        }
        place();
        List<BaseComponent> out = new ArrayList<>();
        if (controlLive()) {
            out.addAll(this.control.stops());
        }
        if (resetShown()) {
            out.add(this.reset);
        }
        return out;
    }
}
