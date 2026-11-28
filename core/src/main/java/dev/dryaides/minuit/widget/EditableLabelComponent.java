package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.function.Function;

/**
 * A title the player renames in place: it reads as text, with a faint underline under the mouse, and turns into a
 * text field on a click (or Enter from the keyboard). Enter hands the new text to {@code onCommit}, which returns
 * null to accept it or a message, shown in the bad colour under the field while it stays open; Tab commits the same
 * way and moves on only once the text is accepted. Escape, or a click elsewhere, puts the old text back. The error line takes {@link #ERROR_LINE} pixels under the box; leave them in
 * the layout.
 *
 * <pre>{@code
 * add(new EditableLabelComponent(at(new Box("name", 10, 8, 140, 16)), room.name(),
 *         name -> name.isBlank() ? words.get("mymod.name_needed") : rename(name)))
 *         .tooltip(words.get("mymod.rename"));
 * }</pre>
 */
public class EditableLabelComponent extends TextFieldComponent {

    /** The room the error line takes under the box: a 2 pixel gap and a text line. */
    public static final int ERROR_LINE = 11;

    private final Function<String, String> onCommit;
    private String committed;
    private boolean editing;
    private String error;
    private boolean wasFocused;

    /** @param onCommit the new text to an error message, or null when it is accepted; a null onCommit accepts all */
    @Incubating
    public EditableLabelComponent(Box box, String text, Function<String, String> onCommit) {
        super(box, text == null ? "" : text, value -> { });
        this.committed = text();
        this.onCommit = onCommit;
    }

    /** The accepted text: what the label shows while not editing. */
    @Incubating
    public String value() {
        return this.committed;
    }

    /** Sets the accepted text from code and leaves editing; {@code onCommit} is not called. */
    @Incubating
    public EditableLabelComponent value(String text) {
        this.committed = text == null ? "" : text;
        stopEditing();
        return this;
    }

    /** True while the label is a field taking the keyboard. */
    @Incubating
    public boolean editing() {
        return this.editing;
    }

    @Override
    public EditableLabelComponent tooltip(String... lines) {
        super.tooltip(lines);
        return this;
    }

    @Override
    public EditableLabelComponent disabled(boolean on, String... reason) {
        super.disabled(on, reason);
        if (on) {
            stopEditing();
        }
        return this;
    }

    private void startEditing() {
        this.editing = true;
        setText(this.committed);
        moveCursor(0, false);
        moveCursor(text().length(), true);
    }

    private void stopEditing() {
        this.editing = false;
        this.error = null;
        invalid();
        setText(this.committed);
    }

    private void commit() {
        String message = this.onCommit == null ? null : this.onCommit.apply(text());
        if (message != null) {
            this.error = message;
            invalid(message);
            sound().deny();
            return;
        }
        this.committed = text();
        stopEditing();
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        boolean gained = this.focused() && !this.wasFocused;
        this.wasFocused = this.focused();
        if (this.editing && !this.focused()) {
            stopEditing();
        } else if (gained && !this.editing && this.active()) {
            startEditing();
        }
        Palette p = theme.palette();
        if (!this.editing) {
            int ink = this.active() ? p.text() : p.disabledText();
            int ty = this.y + (this.h - 8) / 2;
            d.textFit(this.committed, this.x, ty, this.w, ink);
            if (this.active() && (hovered || this.focused())) {
                int width = Math.min(this.w, d.width(this.committed));
                d.fill(this.x, ty + 9, this.x + width, ty + 10, p.textFaint());
            }
            return;
        }
        super.render(d, theme, mx, my, hovered);
        if (this.error != null) {
            d.textFit(this.error, this.x, this.y + this.h + 2, this.w,
                    Ink.readable(p, p.bad(), p.surface() | 0xFF000000, Ink.TEXT));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active() || button != 0 || !isOver(mx, my)) {
            return false;
        }
        if (!this.editing) {
            BaseComponent.click();
            startEditing();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected boolean navigable() {
        return true;
    }

    @Override
    protected boolean activate() {
        if (!this.active() || this.editing) {
            return false;
        }
        BaseComponent.click();
        startEditing();
        return true;
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (!this.editing) {
            if (key == InputKey.ENTER && this.active()) {
                startEditing();
                return true;
            }
            return false;
        }
        if (key == InputKey.ENTER) {
            commit();
            return true;
        }
        if (key == InputKey.TAB) {
            commit();
            return this.editing;
        }
        if (key == InputKey.ESCAPE) {
            stopEditing();
            return false;
        }
        return super.keyPressed(key, shift);
    }

    @Override
    public boolean charTyped(int codepoint) {
        if (!this.editing) {
            return false;
        }
        boolean used = super.charTyped(codepoint);
        if (used && this.error != null) {
            this.error = null;
            invalid();
        }
        return used;
    }
}
