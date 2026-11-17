package dev.dryaides.minuit;

import java.util.List;

/**
 * The strip of {@link WindowComponent#banner}: a band in the section colour with a mark in the variant's colour,
 * the text cut with "..." (whole in its tip), and up to two buttons at its right end.
 */
final class WindowBanner extends BaseComponent {

    static final int HEIGHT = 18;
    static final int BUTTON_H = 14;

    final AlertComponent.Variant variant;
    final String text;
    private final WidgetRow buttons;

    WindowBanner(AlertComponent.Variant variant, String text, ButtonComponent... buttons) {
        super(0, 0, 0, HEIGHT);
        if (buttons.length > 2) {
            throw new IllegalArgumentException("A window banner holds at most 2 buttons");
        }
        this.variant = variant == null ? AlertComponent.Variant.INFO : variant;
        this.text = text == null ? "" : text;
        for (ButtonComponent button : buttons) {
            button.h = Math.min(button.h <= 0 ? BUTTON_H : button.h, BUTTON_H);
            if (button.w <= 0) {
                button.w = Math.max(30, TextMeasure.width(button.label == null ? "" : button.label) + 10);
            }
        }
        this.buttons = buttons.length == 0 ? null : new WidgetRow(List.of(buttons));
    }

    private void placeButtons() {
        if (this.buttons != null) {
            this.buttons.layout();
            this.buttons.x = this.x + this.w - 2 - this.buttons.w;
            this.buttons.y = this.y + (this.h - this.buttons.h) / 2;
            this.buttons.layout();
        }
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        placeButtons();
        Palette p = theme.palette();
        d.fill(this.x, this.y, this.x + this.w, this.y + this.h, p.section());
        int mark = NoticeComponent.tone(p, this.variant);
        d.fill(this.x, this.y, this.x + 2, this.y + this.h, mark);
        int right = this.buttons == null ? this.x + this.w - 4 : this.buttons.x - 4;
        int ink = Ink.readable(p, p.text(), p.section() | 0xFF000000, Ink.TEXT);
        d.textFit(this.text, this.x + 6, this.y + (this.h - 8) / 2, Math.max(0, right - this.x - 6), ink);
        if (this.buttons != null) {
            this.buttons.draw(d, theme, mx, my, this.delta);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        placeButtons();
        return this.buttons != null && this.buttons.isOver(mx, my) && this.buttons.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return this.buttons != null && this.buttons.mouseReleased(mx, my, button);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        if (this.buttons != null && this.buttons.isOver(mx, my)) {
            return this.buttons.tooltipAt(mx, my);
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public List<BaseComponent> stops() {
        if (this.buttons == null) {
            return List.of();
        }
        placeButtons();
        return this.buttons.stops();
    }

    @Override
    public void tick() {
        if (this.buttons != null) {
            this.buttons.tick();
        }
    }
}
