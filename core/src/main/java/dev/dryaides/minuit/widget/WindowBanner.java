package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.Theme;
import java.util.List;

final class WindowBanner extends BaseComponent {

    static final int HEIGHT = 18;
    static final int BUTTON_H = 14;

    final AlertComponent.Variant variant;
    final String text;
    int titleColour;
    IconArt icon;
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
                button.w = Math.max(30, TextMeasure.width(button.label() == null ? "" : button.label()) + 10);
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
        int tone = NoticeComponent.tone(p, this.variant);
        theme.frame().plate(d, p, this.x, this.y, this.w, this.h, p.section(), FrameTint.edge(p, tone));
        int left = this.x + 6;
        if (this.icon != null) {
            this.icon.draw(d, left, this.y + (this.h - this.icon.height()) / 2, tone, 1F);
            left += this.icon.width() + 3;
        }
        int right = this.buttons == null ? this.x + this.w - 4 : this.buttons.x - 4;
        int face = p.section() | 0xFF000000;
        int ink = this.titleColour == 0 ? Ink.readable(p, p.text(), face, Ink.TEXT) : Shapes.readable(this.titleColour, face);
        d.textFit(this.text, left, this.y + (this.h - 8) / 2, Math.max(0, right - left), ink);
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
