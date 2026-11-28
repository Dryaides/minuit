package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.internal.Redraw;
import java.util.List;

final class RowLook {
    static final int FONT_H = 8;
    private static final int HOVER_ALPHA = 40;
    // A selection without focus keeps the primary colour at half strength: palettes have no colour for it,
    // and FrameStyle.selectedFace is close to the well in some themes (soft dark, vanilla dark).
    private static final int IDLE_SELECTION_ALPHA = 0x80;
    private static final int IDLE_SELECTION_HOVER_ALPHA = 0xA0;
    private static final float DISABLED_FADE = 0.45F;
    private static final double READABLE = 4.5D;
    private static final int LINE_H = FONT_H + 2;
    static final int POPUP_ROW = LINE_H + 4;
    static final int POPUP_PAD = 4;
    private static final int EMPTY_PAD = 3;

    private RowLook() {
    }

    static int face(Palette p, boolean active, boolean focused, boolean selected, boolean hovered, float hoverFade) {
        if (!active) {
            return selected ? tint(p, 1F) : 0;
        }
        if (!selected) {
            return hovered ? tint(p, hoverFade) : 0;
        }
        if (focused) {
            return hovered ? p.primaryHover() : p.primary();
        }
        float lit = hovered ? hoverFade : 0F;
        int alpha = Math.round(IDLE_SELECTION_ALPHA + (IDLE_SELECTION_HOVER_ALPHA - IDLE_SELECTION_ALPHA) * lit);
        return Shapes.alpha(p.primary(), alpha);
    }

    static int tint(Palette p, float strength) {
        return Shapes.alpha(p.text(), Math.round(HOVER_ALPHA * strength));
    }

    static int ink(Palette p, int face, boolean selected, boolean active) {
        if (!active) {
            return selected ? Shapes.mix(inkOn(p, p.well()), p.well() | 0xFF000000, DISABLED_FADE) : Ink.readable(p, p.textFaint(), p.well() | 0xFF000000, Ink.MARK);
        }
        if (!selected) {
            return inkOn(p, p.well());
        }
        if (face == p.primary() || face == p.primaryHover()) {
            return p.primaryText();
        }
        return inkOn(p, Shapes.alpha(p.primary(), IDLE_SELECTION_ALPHA));
    }

    static int headingInk(Palette p, boolean active) {
        return active ? Ink.readable(p, p.textFaint(), p.well() | 0xFF000000, Ink.MARK) : ink(p, p.well(), false, false);
    }

    static int softInk(Palette p, int ink) {
        return Shapes.contrast(p.textSoft(), p.well() | 0xFF000000) >= READABLE ? p.textSoft() : ink;
    }

    private static int inkOn(Palette p, int face) {
        return Shapes.textOn(p, Shapes.mix(p.well() | 0xFF000000, face | 0xFF000000, (face >>> 24) / 255F));
    }

    static int textY(int rowY, int rowHeight) {
        return rowY + (rowHeight - FONT_H) / 2;
    }

    static boolean textCut(int rowY, int rowHeight, int viewY, int viewH) {
        int textY = textY(rowY, rowHeight);
        return viewH >= FONT_H && (textY < viewY || textY + FONT_H > viewY + viewH);
    }

    static void drawEmpty(Draw d, Palette p, String text, boolean active, int left, int top, int width, int height) {
        drawEmpty(d, p, text == null ? List.of() : List.of(text), active, left, top, width, height);
    }

    static void drawEmpty(Draw d, Palette p, List<String> paragraphs, boolean active, int left, int top, int width,
                          int height) {
        if (height <= 0) {
            return;
        }
        int room = Math.max(1, width - 2 * EMPTY_PAD);
        List<String> lines = new java.util.ArrayList<>();
        for (String text : paragraphs) {
            if (text != null && !text.isEmpty()) {
                lines.addAll(d.wrapAll(text, room));
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        int count = Math.min(Math.max(1, height / LINE_H), lines.size());
        int lineY = top + Math.max(0, (height - count * LINE_H) / 2) + 1;
        int ink = ink(p, p.well(), false, active);
        int color = active ? softInk(p, ink) : ink;
        int middle = left + width / 2;
        d.scissor(left, top, left + width, top + height);
        for (int i = 0; i < count; i++) {
            String line = i == count - 1 && count < lines.size() ? d.ellipsize(lines.get(i) + Draw.ELLIPSIS, room, wholeOf(paragraphs)) : lines.get(i);
            d.text(line, middle - d.width(line) / 2, lineY + i * LINE_H, color);
        }
        d.endScissor();
    }

    private static String wholeOf(List<String> paragraphs) {
        return paragraphs.stream().filter(t -> t != null && !t.isEmpty()).collect(java.util.stream.Collectors.joining(" "));
    }

    static int emptyHeight(List<String> paragraphs, int width) {
        int room = Math.max(1, width - 2 * EMPTY_PAD);
        int lines = 0;
        for (String text : paragraphs) {
            if (text != null && !text.isEmpty()) {
                lines += TextMeasure.wrapAll(text, room).size();
            }
        }
        return lines == 0 ? 0 : lines * LINE_H + 2 * EMPTY_PAD;
    }

    static boolean barFits(int boxW, int boxH, int barW) {
        return boxW >= barW + 2 && boxH >= 4;
    }

    static void dimBar(Draw d, Palette p, int barX, int barY, int barW, int barH) {
        d.fill(barX, barY, barX + barW, barY + barH, Shapes.alpha(p.well(), Math.round(DISABLED_FADE * 255F)));
    }

    static final class HoverFade {
        private int row = -1;
        private float fade;
        private long lastFrame = -1L;

        void step(int rowNow) {
            long now = Redraw.quietClock();
            long elapsed = lastFrame < 0L ? 0L : Math.max(0L, now - lastFrame);
            lastFrame = now;
            if (rowNow != row) {
                row = rowNow;
                fade = 0F;
            }
            fade = BaseComponent.reducedMotion() ? 1F : Math.min(1F, fade + elapsed / (float) BaseComponent.HOVER_IN_MS);
            if (fade < 1F) {
                Redraw.ask();
            }
        }

        int row() {
            return row;
        }

        float fade() {
            return fade;
        }
    }
}
