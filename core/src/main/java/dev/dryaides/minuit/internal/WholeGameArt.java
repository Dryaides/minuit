package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.FrameStyle;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * The game's GUI art drawn in a minuit theme, for the {@link WholeGame} pack: the widget sprites of the GUI atlas
 * (1.20.2 and later) drawn by the theme's {@link FrameStyle} at the size the game's own sprite has, and the container
 * backgrounds repainted from the game's texture, whose layout they keep. Nothing here reads or holds the game's art;
 * {@link #container} gets the pixels the player's game loaded. Not API.
 */
public final class WholeGameArt {

    /** One texture of the pack: its path under {@code assets/minecraft/textures/}, its pixels and its nine-slice border. */
    public record Sprite(String path, int w, int h, int[] argb, int[] border) {
        /** The {@code .mcmeta} beside a nine-slice sprite, or null for one the game stretches. */
        public String mcmeta() {
            if (this.border == null) {
                return null;
            }
            return "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":" + this.w + ",\"height\":" + this.h
                    + ",\"border\":{\"left\":" + this.border[0] + ",\"top\":" + this.border[1] + ",\"right\":"
                    + this.border[2] + ",\"bottom\":" + this.border[3] + "}}}}";
        }
    }

    /**
     * The game's container backgrounds that hold one panel from their top left corner, by path under
     * {@code textures/}. Others (creative tabs, books, the recipe book) keep the game's look.
     */
    public static final List<String> CONTAINERS = List.of(
            "inventory", "generic_54", "dispenser", "crafting_table", "furnace", "blast_furnace", "smoker", "hopper",
            "shulker_box", "brewing_stand", "enchanting_table", "anvil", "smithing", "grindstone", "stonecutter", "loom",
            "cartography_table", "crafter", "beacon", "villager", "horse").stream()
            .map(name -> "gui/container/" + name + ".png").toList();

    private static final String WIDGET = "gui/sprites/widget/";
    /** The face of the game's panels and the four tones of its slot, as the vanilla textures hold them. */
    private static final int FACE = 0xFFC6C6C6;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int SLOT_FACE = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    /** The rows and columns along a panel's edge that hold its outline and bevel: the theme's panel draws them. */
    private static final int RIM = 4;
    private static final int SLOT = 18;

    private WholeGameArt() {
    }

    /**
     * The widget sprites of the GUI atlas in {@code theme}. A sprite the theme draws from the game's own parts or from
     * images this cannot paint is left out, so the game's art, and the player's packs, stay. A theme whose plain
     * button is the game's own (the vanilla family) gets none: the game already wears it.
     */
    public static List<Sprite> sprites(Theme theme) {
        FrameStyle f = theme.frame();
        Palette p = theme.palette();
        List<Sprite> out = new ArrayList<>();
        Insets bleed = FrameStyle.bleedOf(f);
        for (int state = 0; state < 3; state++) {
            boolean lit = state == 1;
            boolean off = state == 2;
            String name = off ? "button_disabled" : lit ? "button_highlighted" : "button";
            add(out, name, 200, 20, true, d -> {
                int x = bleed.left();
                int y = bleed.top();
                int w = 200 - bleed.left() - bleed.right();
                int h = 20 - bleed.top() - bleed.bottom();
                if (off && (f.buttonLip(h) > 0 || !bleed.equals(Insets.NONE))) {
                    f.button(d, p, x, y, w, h, null, p.disabled(), Shapes.Relief.RAISED);
                } else if (off) {
                    // As ButtonComponent draws a disabled button of a family with no lip.
                    Shapes.rounded(d, x, y, w, h, 3, p.wellEdge());
                    Shapes.rounded(d, x + 1, y + 1, w - 2, h - 2, 2, p.disabled());
                } else {
                    f.button(d, p, x, y, w, h, null, lit ? p.raisedHover() : p.raised(), Shapes.Relief.RAISED);
                }
            });
        }
        for (boolean lit : new boolean[] {false, true}) {
            String hi = lit ? "_highlighted" : "";
            add(out, "text_field" + hi, 200, 20, true, d -> f.field(d, p, 0, 0, 200, 20, lit));
            add(out, "slider" + hi, 200, 20, true, d -> f.sliderBar(d, p, 0, 0, 200, 20, lit, true));
            add(out, "slider_handle" + hi, 8, 20, true, d -> f.sliderHandle(d, p, 0, 0, 20, lit));
            add(out, "tab" + hi, 130, 24, true, d -> f.tab(d, p, 0, 0, 130, 24, false, lit));
            add(out, "tab_selected" + hi, 130, 24, true, d -> f.tab(d, p, 0, 0, 130, 24, true, lit));
            add(out, "checkbox" + hi, 20, 20, false, d -> f.checkbox(d, p, 0, 0, 20, false, lit, true));
            add(out, "checkbox_selected" + hi, 20, 20, false, d -> f.checkbox(d, p, 0, 0, 20, true, lit, true));
        }
        // The game draws the scroller's track and thumb as two sprites; the theme draws both in one call.
        add(out, "scroller_background", 6, 32, true, d -> f.scroller(d, p, 0, 0, 32, 0, 0, false));
        add(out, "scroller", 6, 32, true, d -> f.scroller(d, p, 0, 0, 32, 0, 32, false));
        return out.isEmpty() || !out.get(0).path().endsWith("/button.png") ? List.of() : out;
    }

    private interface Art {
        void draw(RasterDraw d);
    }

    private static void add(List<Sprite> out, String name, int w, int h, boolean nineSlice, Art art) {
        RasterDraw d = new RasterDraw(w, h);
        art.draw(d);
        if (d.borrowed()) {
            return;
        }
        int[] px = d.pixels();
        out.add(new Sprite(WIDGET + name + ".png", w, h, px, nineSlice ? border(px, w, h) : null));
    }

    /**
     * The nine-slice border that rebuilds {@code px} at any size: the columns and rows on each side of the middle
     * ones that equal the middle one. A sprite with no repeated middle keeps one middle column or row to tile.
     */
    static int[] border(int[] px, int w, int h) {
        int midX = w / 2;
        int left = midX;
        while (left > 0 && sameColumn(px, w, h, left - 1, midX)) {
            left--;
        }
        int right = midX;
        while (right < w - 1 && sameColumn(px, w, h, right + 1, midX)) {
            right++;
        }
        int midY = h / 2;
        int top = midY;
        while (top > 0 && sameRow(px, w, top - 1, midY)) {
            top--;
        }
        int bottom = midY;
        while (bottom < h - 1 && sameRow(px, w, bottom + 1, midY)) {
            bottom++;
        }
        return new int[] {left, top, w - 1 - right, h - 1 - bottom};
    }

    private static boolean sameColumn(int[] px, int w, int h, int a, int b) {
        for (int y = 0; y < h; y++) {
            if (px[y * w + a] != px[y * w + b]) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameRow(int[] px, int w, int a, int b) {
        for (int x = 0; x < w; x++) {
            if (px[a * w + x] != px[b * w + x]) {
                return false;
            }
        }
        return true;
    }

    /**
     * A container background repainted in {@code theme}, or null to keep the game's. The panel that starts at the
     * texture's top left (its face the game's grey at 4, 4) is drawn again by the theme's {@link FrameStyle#panel},
     * each slot well found in it by the theme's {@link FrameStyle#slot}; the other greys inside it (wells of other
     * sizes, the arrow and flame backs, the player's black box) move along a ramp from the game's tones to the
     * palette's. Coloured pixels, transparent holes inside the rim (the advancement window's map) and everything
     * outside the panel stay as loaded. Textures of a high-resolution pack (taller than 256) and panels in another look
     * than the game's keep the game's art.
     */
    public static int[] container(Theme theme, int w, int h, int[] src) {
        if (w < SLOT || h < SLOT || h > 256 || src[4 * w + 4] != FACE) {
            return null;
        }
        boolean[] inside = new boolean[w * h];
        int[] box = flood(src, w, h, 4, 4, inside);
        int bx = box[0];
        int by = box[1];
        int bw = box[2] - bx + 1;
        int bh = box[3] - by + 1;
        FrameStyle f = theme.frame();
        Palette p = theme.palette();
        RasterDraw panel = new RasterDraw(w, h);
        f.panel(panel, p, bx, by, bw, bh);
        if (panel.borrowed()) {
            return null;
        }
        int[] face = panel.pixels();
        int[] ramp = {0xFF000000, p.wellEdge(), p.frameDark(), p.well(), face[(by + bh / 2) * w + bx + bw / 2],
                p.frameLight()};
        int[] out = src.clone();
        for (int y = by; y < by + bh; y++) {
            for (int x = bx; x < bx + bw; x++) {
                int i = y * w + x;
                int c = src[i];
                int edge = Math.min(Math.min(x - bx, y - by), Math.min(bx + bw - 1 - x, by + bh - 1 - y));
                if (!inside[i]) {
                    out[i] = (c >>> 24) == 0 && edge < RIM ? face[i] : c;
                } else if (edge < RIM || c == FACE) {
                    out[i] = face[i];
                } else if (grey(c)) {
                    out[i] = ramp(ramp, c);
                }
            }
        }
        RasterDraw slots = new RasterDraw(w, h, out);
        for (int y = by; y <= by + bh - SLOT; y++) {
            for (int x = bx; x <= bx + bw - SLOT; x++) {
                if (isSlot(src, w, x, y)) {
                    for (int sy = y; sy < y + SLOT; sy++) {
                        System.arraycopy(face, sy * w + x, out, sy * w + x, SLOT);
                    }
                    f.slot(slots, p, x, y, false, false);
                    keepColours(src, out, w, x, y, bx, by, bw, bh);
                }
            }
        }
        return slots.borrowed() ? null : out;
    }

    /** Puts back the coloured and transparent pixels of a slot well, such as the ingot ghost of the 1.16 smithing table. */
    private static void keepColours(int[] src, int[] out, int w, int x, int y, int bx, int by, int bw, int bh) {
        for (int sy = y; sy < y + SLOT; sy++) {
            for (int sx = x; sx < x + SLOT; sx++) {
                int i = sy * w + sx;
                int edge = Math.min(Math.min(sx - bx, sy - by), Math.min(bx + bw - 1 - sx, by + bh - 1 - sy));
                if (edge >= RIM && !grey(src[i])) {
                    out[i] = src[i];
                }
            }
        }
    }

    /** The game's empty slot: dark top and left, light bottom and right, its two odd corners in the face grey. */
    private static boolean isSlot(int[] src, int w, int x, int y) {
        if (src[y * w + x] != SLOT_DARK || src[(y + 8) * w + x + 8] != SLOT_FACE
                || src[y * w + x + 17] != SLOT_FACE || src[(y + 17) * w + x] != SLOT_FACE) {
            return false;
        }
        for (int i = 0; i < 17; i++) {
            if (src[y * w + x + i] != SLOT_DARK || src[(y + i) * w + x] != SLOT_DARK
                    || src[(y + 17) * w + x + 1 + i] != SLOT_LIGHT || src[(y + 1 + i) * w + x + 17] != SLOT_LIGHT) {
                return false;
            }
        }
        return true;
    }

    /** Marks the opaque pixels joined to x, y and returns their bounds: min x, min y, max x, max y. */
    private static int[] flood(int[] src, int w, int h, int x0, int y0, boolean[] inside) {
        int[] box = {x0, y0, x0, y0};
        int[] stack = new int[w * h];
        int top = 0;
        stack[top++] = y0 * w + x0;
        inside[y0 * w + x0] = true;
        while (top > 0) {
            int i = stack[--top];
            int x = i % w;
            int y = i / w;
            box[0] = Math.min(box[0], x);
            box[1] = Math.min(box[1], y);
            box[2] = Math.max(box[2], x);
            box[3] = Math.max(box[3], y);
            int[] next = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, y > 0 ? i - w : -1, y < h - 1 ? i + w : -1};
            for (int n : next) {
                if (n >= 0 && !inside[n] && (src[n] >>> 24) != 0) {
                    inside[n] = true;
                    stack[top++] = n;
                }
            }
        }
        return box;
    }

    private static boolean grey(int c) {
        int r = c >> 16 & 0xFF;
        return (c >>> 24) != 0 && r == (c >> 8 & 0xFF) && r == (c & 0xFF);
    }

    /** The game's grey levels where the ramp's colours sit: black, slot dark, panel shadow, slot face, panel face, white. */
    private static final int[] LEVELS = {0x00, 0x37, 0x55, 0x8B, 0xC6, 0xFF};

    /** Grey {@code c} carried to the palette: between the two levels round it, mixed as far as it sits between them. */
    static int ramp(int[] colors, int c) {
        int g = c & 0xFF;
        int i = 0;
        while (i < LEVELS.length - 2 && g > LEVELS[i + 1]) {
            i++;
        }
        float t = (g - LEVELS[i]) / (float) (LEVELS[i + 1] - LEVELS[i]);
        int mixed = Shapes.mix(colors[i], colors[i + 1], Math.max(0F, Math.min(1F, t)));
        int a = (mixed >>> 24) * (c >>> 24) / 255;
        return a << 24 | mixed & 0xFFFFFF;
    }
}
