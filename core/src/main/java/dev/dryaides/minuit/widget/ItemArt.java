package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.draw.TextureIcon;
import dev.dryaides.minuit.theme.Palette;
import java.util.List;

public final class ItemArt {
    static final int ITEM_ROW = 18;
    public static final int MARK = 9;
    private static final int VEIL_ALPHA = 0xA0;

    private ItemArt() {
    }

    public static boolean isItem(IconArt art) {
        return art instanceof ItemView;
    }

    public static float scale(Draw d, int extent, int room) {
        if (extent <= 0 || extent <= room) {
            return 1F;
        }
        int gs = Math.max(1, d.pixelScale());
        int n = Math.min(gs, (int) Math.floor(gs * (float) room / extent));
        return n < 1 ? room / (float) extent : n / (float) gs;
    }

    public static float scale(Draw d, IconArt art, int room) {
        int t = Math.max(1, art.texels());
        int extent = Math.max(art.width(), art.height());
        if (!(art instanceof Glyph)) {
            return extent <= room ? 1F : room / (float) extent;
        }
        if (t == 1 || art instanceof TextureIcon texture && texture.usesBase(d)) {
            return scale(d, extent, room);
        }
        int gs = Math.max(1, d.pixelScale());
        int source = extent * t;
        int k = (int) Math.floor(Math.min(room, extent) * gs / (double) source);
        if (k < 1) {
            return scale(d, extent, room);
        }
        return k * t / (float) gs;
    }

    static int side(Draw d, IconArt art, int room) {
        if (art == null) {
            return 0;
        }
        return Math.round(Math.max(art.width(), art.height()) * scale(d, art, room));
    }

    static int sideFor(IconArt art, int room) {
        if (art == null) {
            return 0;
        }
        return Math.min(room, Math.max(art.width(), art.height()));
    }

    public static int fit(Draw d, IconArt art, int x, int y, int room, boolean enabled) {
        return fit(d, null, art, x, y, room, 0xFFFFFFFF, enabled);
    }

    public static int fit(Draw d, Palette p, IconArt art, int x, int y, int room, int color, boolean enabled) {
        if (art == null || room <= 0) {
            return 0;
        }
        float s = scale(d, art, room);
        int w = Math.round(art.width() * s);
        int h = Math.round(art.height() * s);
        int left = x + (room - w) / 2;
        int top = y + (room - h) / 2;
        if (s == 1F) {
            art.draw(d, left, top, color, 1F);
        } else {
            d.push(left, top, s);
            art.draw(d, 0, 0, color, 1F);
            d.pop();
        }
        if (!enabled && isItem(art)) {
            int veil = p == null ? 0x000000 : p.surface();
            d.fill(left, top, left + w, top + h, ((VEIL_ALPHA & 0xFF) << 24) | (veil & 0xFFFFFF));
        }
        return Math.max(w, h);
    }

    static int inRow(Draw d, Palette p, IconArt art, int left, int top, int bandH, int room, int color, boolean enabled) {
        if (art == null || room <= 0) {
            return 0;
        }
        float s = scale(d, art, room);
        int w = Math.round(art.width() * s);
        int h = Math.round(art.height() * s);
        int y = top + (bandH - h) / 2;
        if (s == 1F) {
            art.draw(d, left, y, color, 1F);
        } else {
            d.push(left, y, s);
            art.draw(d, 0, 0, color, 1F);
            d.pop();
        }
        if (!enabled && isItem(art)) {
            int veil = p == null ? 0x000000 : p.surface();
            d.fill(left, y, left + w, y + h, ((VEIL_ALPHA & 0xFF) << 24) | (veil & 0xFFFFFF));
        }
        return w;
    }

    static int rowWidth(IconArt art, int room) {
        if (art == null) {
            return 0;
        }
        int extent = Math.max(art.width(), art.height());
        return extent <= room ? art.width() : Math.max(1, room * art.width() / extent);
    }

    public static IconArt fitted(IconArt art, int room) {
        if (art == null || art.width() <= room && art.height() <= room) {
            return art;
        }
        return new Fitted(art, room);
    }

    private record Fitted(IconArt art, int room) implements IconArt {
        @Override
        public int width() {
            return rowWidth(this.art, this.room);
        }

        @Override
        public int height() {
            return Math.max(1, this.room * this.art.height() / Math.max(this.art.width(), this.art.height()));
        }

        @Override
        public void draw(Draw d, int x, int y, int color, float alpha) {
            float s = scale(d, this.art, this.room);
            int left = x + Math.round((width() - this.art.width() * s) / 2F);
            int top = y + Math.round((height() - this.art.height() * s) / 2F);
            d.push(left, top, s);
            this.art.draw(d, 0, 0, color, alpha);
            d.pop();
        }
    }

    static void decorations(Draw d, ItemView item, int x, int y) {
        if (item == null) {
            return;
        }
        d.itemDecorations(item, x, y, item.count() > 1 ? SlotComponent.shortCount(item.count()) : null);
    }

    static List<String> nameTip(ItemView item) {
        return TipLines.item(item, name(item));
    }

    public static String name(ItemView item) {
        if (item == null || item.id() == null) {
            return "";
        }
        String n = ItemLookup.game().name(item.id());
        if (n != null && !n.isBlank()) {
            return n;
        }
        String id = item.id();
        int colon = id.indexOf(':');
        String path = colon >= 0 ? id.substring(colon + 1) : id;
        StringBuilder out = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
