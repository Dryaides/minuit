package dev.dryaides.minuit;

import java.util.List;

/**
 * A fixed sample of real components drawn in {@code look} rather than the page's theme: the theme page's preview of
 * the look being edited. Inert: it takes no click, no focus and no Tab stop, and its parts never join the panel.
 */
final class LookSample extends BaseComponent {

    static final int HEIGHT = 74;

    private final Theme look;
    private final String body;
    private final String muted;
    private final String row;
    private final ButtonComponent main;
    private final ButtonComponent plain;
    private final ToggleComponent on;
    private final ToggleComponent off;
    private final SliderComponent slider;
    private final TextFieldComponent field;
    private final List<BaseComponent> parts;

    LookSample(Box box, Theme look, Words words) {
        super(box);
        this.look = look;
        this.body = words.get("minuit.picker.sample.body");
        this.muted = words.get("minuit.picker.sample.muted");
        this.row = words.get("minuit.picker.sample.row");
        Box none = new Box("sample", 0, 0, 1, 1);
        this.main = ButtonComponent.small(none, words.get("minuit.picker.sample.main"), () -> { })
                .style(ButtonComponent.Style.PRIMARY);
        this.plain = ButtonComponent.small(none, words.get("minuit.picker.sample.plain"), () -> { });
        this.on = new ToggleComponent(none, "", true, v -> { });
        this.off = new ToggleComponent(none, "", false, v -> { });
        this.slider = new SliderComponent(none, 0, 100, 60, v -> { });
        this.field = new TextFieldComponent(none, words.get("minuit.picker.sample.field"), v -> { });
        this.parts = List.of(this.main, this.plain, this.on, this.off, this.slider, this.field);
    }

    /** The parts follow the sample's box, which the list scrolls. */
    private void place() {
        int pad = 6;
        int left = this.x + pad;
        int right = this.x + this.w - pad;
        int half = (right - left - 6) / 2;
        int col = left + half + 6;
        put(this.main, left, this.y + pad, TextMeasure.width(this.main.label) + 12, 16);
        put(this.plain, this.main.x + this.main.w + 4, this.y + pad, TextMeasure.width(this.plain.label) + 12, 16);
        put(this.on, col, this.y + pad + 2, ToggleComponent.SWITCH, 12);
        put(this.off, col + ToggleComponent.SWITCH + 6, this.y + pad + 2, ToggleComponent.SWITCH, 12);
        // The sizes SettingsPanel gives the same controls in its rows.
        put(this.field, left, this.y + pad + 22, half, 14);
        put(this.slider, col, this.y + pad + 23, Math.min(half, 120), 12);
    }

    private static void put(BaseComponent part, int x, int y, int w, int h) {
        part.x = x;
        part.y = y;
        part.w = w;
        part.h = h;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        place();
        Palette p = this.look.palette();
        this.look.frame().panel(d, p, this.x, this.y, this.w, this.h);
        for (BaseComponent part : this.parts) {
            // No mouse: the sample never shows a hover of the real cursor.
            part.draw(d, this.look, -1, -1, 0F);
        }
        int left = this.x + 6;
        int width = this.w - 12;
        int text = this.y + 6 + 40;
        d.textFit(this.body, left, text, width / 2 - 3, p.text());
        d.textFit(this.muted, left, text + 11, width / 2 - 3, p.textFaint());
        int rowX = left + width / 2 + 3;
        int rowW = width - width / 2 - 3;
        // Drawn as the rail draws its selected entry in this look.
        int face = RowLook.face(p, true, true, true, false, 0F);
        if (face >>> 24 != 0) {
            this.look.frame().row(d, p, rowX, text - 2, rowW, 12, face);
        }
        d.textFit(this.row, rowX + 3, text, rowW - 6, RowLook.ink(p, face, true, true));
    }
}
