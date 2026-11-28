package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.theme.Theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The game's GUI art drawn in a minuit theme, for the {@link WholeGame} pack: the widget sprites of the GUI atlas
 * (1.20.2 and later) drawn by the theme's {@link FrameStyle} at the size the game's own sprite has, and the container
 * backgrounds repainted from the game's texture, whose layout they keep. Nothing here reads or holds the game's art;
 * {@link #container} gets the pixels the player's game loaded. Not API.
 */
public final class WholeGameArt {

    public record Sprite(String path, int w, int h, int[] argb, int[] border, int scale) {
        public Sprite(String path, int w, int h, int[] argb, int[] border) {
            this(path, w, h, argb, border, 1);
        }

        public int texW() {
            return this.w * this.scale;
        }

        public int texH() {
            return this.h * this.scale;
        }

        public String mcmeta() {
            if (this.border == null) {
                return this.scale > 1 && !this.path.startsWith(ATLAS) ? "{\"texture\":{\"blur\":true}}" : null;
            }
            return "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":" + this.w + ",\"height\":" + this.h
                    + ",\"border\":{\"left\":" + this.border[0] + ",\"top\":" + this.border[1] + ",\"right\":"
                    + this.border[2] + ",\"bottom\":" + this.border[3] + "}}}}";
        }
    }

    private static final String ATLAS = "gui/sprites/";

    /**
     * Texels per GUI pixel of a smooth family's widget sprites. The GUI atlas is sampled nearest with no mipmaps
     * (1.21.1 and 26.x), so a screen pixel takes one texel: 12 is a multiple of GUI scales 1, 2, 3, 4 and 6, where
     * every screen pixel then samples the same spot of its GUI pixel and edges stay even.
     */
    static final int SPRITE_SCALE = 12;
    /**
     * Texels over which a smooth widget sprite's edge fades: a quarter GUI pixel, so a nearest sample still lands
     * inside the fade at GUI scales 2 to 4 and the edge keeps its anti-aliasing.
     */
    static final float SPRITE_RAMP = 3F;
    private static final int SPRITE_MIDDLE = 16;
    /**
     * Texels per GUI pixel of a smooth family's container backgrounds, textures of their own that the pack asks to
     * filter linearly: at GUI scales 2 to 4 a screen pixel blends at most two texels, both inside one GUI pixel's
     * block where the art is the game's square pixels, across the fade where it is a smooth edge.
     */
    static final int CONTAINER_SCALE = 4;
    private static final float CONTAINER_RAMP = 1F;

    public static final List<String> CONTAINERS = List.of(
            "inventory", "generic_54", "dispenser", "crafting_table", "furnace", "blast_furnace", "smoker", "hopper",
            "shulker_box", "brewing_stand", "enchanting_table", "anvil", "smithing", "grindstone", "stonecutter", "loom",
            "cartography_table", "crafter", "beacon", "villager", "horse", "creative_inventory/tab_items",
            "creative_inventory/tab_inventory", "creative_inventory/tab_item_search").stream()
            .map(name -> "gui/container/" + name + ".png").toList();

    public static final String RECIPE_BOOK = "gui/recipe_book.png";

    public static final List<String> BOOK_SPRITES = bookSprites();

    private static List<String> bookSprites() {
        List<String> out = new ArrayList<>();
        for (String name : new String[] {"filter", "furnace_filter"}) {
            for (String state : new String[] {"_enabled", "_disabled"}) {
                out.add("recipe_book/" + name + state);
                out.add("recipe_book/" + name + state + "_highlighted");
            }
        }
        for (String name : new String[] {"page_forward", "page_backward"}) {
            out.add("recipe_book/" + name);
            out.add("recipe_book/" + name + "_highlighted");
        }
        for (String name : new String[] {"slot_craftable", "slot_many_craftable", "slot_uncraftable",
                "slot_many_uncraftable", "tab", "tab_selected"}) {
            out.add("recipe_book/" + name);
        }
        for (String side : new String[] {"top", "bottom"}) {
            for (String state : new String[] {"selected", "unselected"}) {
                for (int i = 1; i <= 7; i++) {
                    out.add("container/creative_inventory/tab_" + side + "_" + state + "_" + i);
                }
            }
        }
        out.add("container/creative_inventory/scroller");
        out.add("container/creative_inventory/scroller_disabled");
        return out.stream().map(name -> "gui/sprites/" + name + ".png").toList();
    }

    public static final List<String> PANEL_SPRITES = List.of(
            "container/anvil/error", "container/anvil/text_field", "container/anvil/text_field_disabled",
            "container/beacon/button", "container/beacon/button_disabled", "container/beacon/button_highlighted",
            "container/beacon/button_selected", "container/beacon/cancel", "container/beacon/confirm",
            "container/blast_furnace/burn_progress", "container/blast_furnace/lit_progress",
            "container/brewing_stand/brew_progress", "container/brewing_stand/bubbles",
            "container/brewing_stand/fuel_length", "container/cartography_table/error",
            "container/cartography_table/locked", "container/crafter/disabled_slot",
            "container/crafter/powered_redstone", "container/crafter/unpowered_redstone",
            "container/enchanting_table/enchantment_slot", "container/enchanting_table/enchantment_slot_disabled",
            "container/enchanting_table/enchantment_slot_highlighted", "container/enchanting_table/level_1",
            "container/enchanting_table/level_1_disabled", "container/enchanting_table/level_2",
            "container/enchanting_table/level_2_disabled", "container/enchanting_table/level_3",
            "container/enchanting_table/level_3_disabled", "container/furnace/burn_progress",
            "container/furnace/lit_progress", "container/grindstone/error", "container/horse/armor_slot",
            "container/horse/chest_slots", "container/horse/llama_armor_slot", "container/horse/saddle_slot",
            "container/inventory/effect_background", "container/inventory/effect_background_ambient",
            "container/inventory/effect_background_large", "container/inventory/effect_background_small",
            "container/loom/banner_slot", "container/loom/dye_slot", "container/loom/error", "container/loom/pattern",
            "container/loom/pattern_highlighted", "container/loom/pattern_selected", "container/loom/pattern_slot",
            "container/loom/scroller", "container/loom/scroller_disabled", "container/smithing/error",
            "container/smoker/burn_progress", "container/smoker/lit_progress", "container/stonecutter/recipe",
            "container/stonecutter/recipe_highlighted", "container/stonecutter/recipe_selected",
            "container/stonecutter/scroller", "container/stonecutter/scroller_disabled",
            "container/villager/discount_strikethrough", "container/villager/experience_bar_background",
            "container/villager/experience_bar_current", "container/villager/experience_bar_result",
            "container/villager/out_of_stock", "container/villager/scroller", "container/villager/scroller_disabled",
            "container/villager/trade_arrow", "container/villager/trade_arrow_out_of_stock",
            "recipe_book/button", "recipe_book/button_highlighted").stream()
            .map(name -> "gui/sprites/" + name + ".png").toList();

    public static final String ADVANCEMENT_WINDOW = "gui/advancements/window.png";

    public static final List<String> ADVANCEMENT_SPRITES = advancementSprites();

    public static final List<String> BOSS_BAR_COLOURS = List.of("pink", "blue", "red", "green", "yellow", "purple",
            "white");

    public static final List<String> MENU_GROUNDS = List.of("menu_background", "inworld_menu_background",
            "menu_list_background", "inworld_menu_list_background", "header_separator", "footer_separator",
            "inworld_header_separator", "inworld_footer_separator").stream().map(name -> "gui/" + name + ".png").toList();

    public static final List<String> RECIPE_OVERLAYS = recipeOverlays();

    private static List<String> recipeOverlays() {
        List<String> out = new ArrayList<>();
        out.add("gui/sprites/recipe_book/overlay_recipe.png");
        for (String kind : new String[] {"crafting", "furnace"}) {
            for (String state : new String[] {"", "_highlighted", "_disabled", "_disabled_highlighted"}) {
                out.add("gui/sprites/recipe_book/" + kind + "_overlay" + state + ".png");
            }
        }
        return out;
    }

    private static final int OVERLAY_W = 32;
    private static final int OVERLAY_H = 32;

    public static int[] overlayBorder(String path, int w, int h) {
        return path.endsWith("/overlay_recipe.png") && w == OVERLAY_W && h == OVERLAY_H ? new int[] {4, 4, 4, 4} : null;
    }

    public static int[] menuGround(Theme theme, String path, int w, int h, int[] src) {
        Palette p = theme.palette();
        boolean separator = path.endsWith("_separator.png");
        int[] out = new int[w * h];
        for (int i = 0; i < out.length; i++) {
            int a = src[i] >>> 24;
            int rgb = src[i] & 0xFFFFFF;
            if (a == 0) {
                out[i] = 0;
            } else if (separator && rgb == 0xFFFFFF) {
                out[i] = a << 24 | p.frameLight() & 0xFFFFFF;
            } else if (rgb != 0) {
                return null;
            } else if (separator) {
                out[i] = a << 24 | p.wellEdge() & 0xFFFFFF;
            } else {
                out[i] = veil(path.contains("_list_") ? p.well() : p.surface(), a);
            }
        }
        return out;
    }

    static int veil(int c, int alpha) {
        for (int a = alpha; a <= 255; a = a == 255 ? 256 : Math.min(255, a + 8)) {
            int out = 0xFF000000 | c;
            for (int step = 0; step <= 12; step++) {
                if (Shapes.contrast(0xFFFFFFFF, Shapes.mix(WholeGame.LIGHT_WORLD, out, a / 255F)) >= 4.6) {
                    return a << 24 | out & 0xFFFFFF;
                }
                out = Shapes.mix(out, 0xFF000000, 0.15F);
            }
        }
        return 0xFF000000;
    }

    public static int[] overlay(Theme theme, String path, int w, int h, int[] src) {
        if (w < 1 || h < 1 || h > 256) {
            return null;
        }
        if (path.endsWith("/overlay_recipe.png")) {
            return onPanel(theme, path, w, h, src);
        }
        if (!gameButton(src, path.contains("_disabled"))) {
            return null;
        }
        Palette p = theme.palette();
        int face = path.contains("_highlighted") ? p.raisedHover() : p.raised();
        int dark = Shapes.mix(face, 0xFF000000, 0.45F);
        int light = Shapes.mix(face, 0xFFFFFFFF, 0.35F);
        int[] ramp = {0xFF000000, Shapes.mix(dark, 0xFF000000, 0.3F), dark, face, face, light};
        int[] out = src.clone();
        for (int i = 0; i < out.length; i++) {
            int a = out[i] & 0xFF000000;
            int grey = switch (out[i] & 0xFFFFFF) {
                case 0x8892C9 -> 0x8B8B8B;
                case 0x00031E -> 0x000000;
                case 0x5F647F -> 0x373737;
                case 0x444964 -> 0x555555;
                default -> -1;
            };
            if (a != 0 && grey >= 0) {
                out[i] = a | grey;
            }
            if (grey(out[i])) {
                out[i] = ramp(ramp, out[i]);
            }
        }
        return out;
    }

    private static List<String> advancementSprites() {
        List<String> out = new ArrayList<>();
        String[][] sides = {{"above", "left", "middle", "right"}, {"below", "left", "middle", "right"},
                {"left", "top", "middle", "bottom"}, {"right", "top", "middle", "bottom"}};
        for (String[] side : sides) {
            for (int i = 1; i < side.length; i++) {
                out.add("tab_" + side[0] + "_" + side[i]);
                out.add("tab_" + side[0] + "_" + side[i] + "_selected");
            }
        }
        for (String kind : new String[] {"task", "goal", "challenge"}) {
            out.add(kind + "_frame_obtained");
            out.add(kind + "_frame_unobtained");
        }
        return out.stream().map(name -> "gui/sprites/advancements/" + name + ".png").toList();
    }

    public static String bossBarPath(String colour, String part) {
        return "gui/sprites/boss_bar/" + colour + "_" + part + ".png";
    }

    public static int[][] bossBar(Theme theme, int w, int h, int[] src) {
        if (w != 182 || h != 5 || (src[h / 2 * w + w / 2] >>> 24) == 0) {
            return null;
        }
        int colour = 0xFF000000 | src[h / 2 * w + w / 2];
        FrameStyle f = theme.frame();
        Palette p = theme.palette();
        RasterDraw empty = new RasterDraw(w, h);
        f.bar(empty, p, 0, 0, w, h, 0F, colour);
        RasterDraw full = new RasterDraw(w, h);
        f.bar(full, p, 0, 0, w, h, 1F, colour);
        return empty.borrowed() || full.borrowed() ? null : new int[][] {empty.pixels(), full.pixels()};
    }

    private static final String WIDGET = "gui/sprites/widget/";
    private static final String HUD = "gui/sprites/hud/";
    private static final int FACE = 0xFFC6C6C6;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int SLOT_FACE = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int RIM = 4;
    private static final int SLOT = 18;

    private WholeGameArt() {
    }

    public static List<Sprite> sprites(Theme theme) {
        List<Sprite> out = new ArrayList<>(widgets(theme));
        out.addAll(hud(theme));
        return out;
    }

    public static boolean paints(Theme theme) {
        if (theme == null) {
            return false;
        }
        Insets bleed = FrameStyle.bleedOf(theme.frame());
        RasterDraw d = new RasterDraw(200, 20);
        theme.frame().button(d, theme.palette(), bleed.left(), bleed.top(), 200 - bleed.left() - bleed.right(),
                20 - bleed.top() - bleed.bottom(), null, theme.palette().raised(), Shapes.Relief.RAISED);
        return !d.borrowed();
    }

    public static List<Sprite> hud(Theme theme) {
        List<Sprite> out = new ArrayList<>();
        if (paints(theme)) {
            hud(out, theme.frame(), theme.palette());
        }
        return out;
    }

    public static List<Sprite> widgets(Theme theme) {
        return theme == null ? List.of() : widgets(theme, theme.frame().smooth() ? SPRITE_SCALE : 1);
    }

    private static List<Sprite> widgets(Theme theme, int s) {
        FrameStyle f = theme.frame();
        Palette p = theme.palette();
        List<Sprite> out = new ArrayList<>();
        Insets bleed = FrameStyle.bleedOf(f);
        for (int state = 0; state < 3; state++) {
            boolean lit = state == 1;
            boolean off = state == 2;
            String name = off ? "button_disabled" : lit ? "button_highlighted" : "button";
            add(out, name, 200, 20, s, true, d -> {
                int x = bleed.left();
                int y = bleed.top();
                int w = 200 - bleed.left() - bleed.right();
                int h = 20 - bleed.top() - bleed.bottom();
                if (off && (f.buttonLip(h) > 0 || !bleed.equals(Insets.NONE))) {
                    f.button(d, p, x, y, w, h, null, p.disabled(), Shapes.Relief.RAISED);
                } else if (off) {
                    Shapes.rounded(d, x, y, w, h, 3, p.wellEdge());
                    Shapes.rounded(d, x + 1, y + 1, w - 2, h - 2, 2, p.disabled());
                } else {
                    f.button(d, p, x, y, w, h, null, lit ? p.raisedHover() : p.raised(), Shapes.Relief.RAISED);
                }
            });
        }
        for (boolean lit : new boolean[] {false, true}) {
            String hi = lit ? "_highlighted" : "";
            add(out, "text_field" + hi, 200, 20, s, true, d -> f.field(d, p, 0, 0, 200, 20, lit));
            add(out, "slider" + hi, 200, 20, s, true, d -> f.sliderBar(d, p, 0, 0, 200, 20, lit, true));
            add(out, "slider_handle" + hi, 8, 20, s, true, d -> f.sliderHandle(d, p, 0, 0, 20, lit));
            add(out, "tab" + hi, 130, 24, s, true, d -> f.tab(d, p, 0, 0, 130, 24, false, lit));
            add(out, "tab_selected" + hi, 130, 24, s, true, d -> f.tab(d, p, 0, 0, 130, 24, true, lit));
            add(out, "checkbox" + hi, 20, 20, s, false, d -> f.checkbox(d, p, 0, 0, 20, false, lit, true));
            add(out, "checkbox_selected" + hi, 20, 20, s, false, d -> f.checkbox(d, p, 0, 0, 20, true, lit, true));
        }
        // The game draws the scroller's track and thumb as two sprites; the theme draws both in one call.
        add(out, "scroller_background", 6, 32, s, true, d -> f.scroller(d, p, 0, 0, 32, 0, 0, false));
        add(out, "scroller", 6, 32, s, true, d -> f.scroller(d, p, 0, 0, 32, 0, 32, false));
        return out.isEmpty() || !out.get(0).path().endsWith("/button.png") ? List.of() : out;
    }

    public static final String LEGACY_WIDGETS = "gui/widgets.png";

    public static int[] legacyWidgets(Theme menus, Theme hud, int w, int h, int[] src) {
        if (w != 256 || h != 256 || menus == null && hud == null) {
            return null;
        }
        int[] out = src.clone();
        if (menus != null) {
            for (Sprite s : widgets(menus, 1)) {
                String name = s.path().substring(WIDGET.length());
                int row = name.equals("button_disabled.png") ? 46 : name.equals("button.png") ? 66
                        : name.equals("button_highlighted.png") ? 86 : -1;
                if (row >= 0) {
                    paste(out, s.argb(), 200, 20, 0, row, 20);
                }
            }
        }
        if (hud != null) {
            for (Sprite s : hud(hud)) {
                switch (s.path().substring(HUD.length())) {
                    case "hotbar.png" -> paste(out, s.argb(), 182, 22, 0, 0, 22);
                    case "hotbar_selection.png" -> paste(out, s.argb(), 24, 24, 0, 22, 22);
                    case "hotbar_offhand_left.png" -> paste(out, s.argb(), 29, 24, 24, 22, 24);
                    case "hotbar_offhand_right.png" -> paste(out, s.argb(), 29, 24, 53, 22, 24);
                    default -> {
                    }
                }
            }
        }
        return out;
    }

    private static void paste(int[] atlas, int[] px, int w, int cell, int x, int y, int rows) {
        for (int r = 0; r < cell; r++) {
            Arrays.fill(atlas, (y + r) * 256 + x, (y + r) * 256 + x + w, 0);
        }
        for (int r = 0; r < rows && r * w < px.length; r++) {
            System.arraycopy(px, r * w, atlas, (y + r) * 256 + x, w);
        }
    }

    private interface Art {
        void draw(RasterDraw d);
    }

    private static void hud(List<Sprite> out, FrameStyle f, Palette p) {
        RasterDraw bar = new RasterDraw(182, 22);
        f.hotbar(bar, p, 0, 0);
        if (bar.borrowed()) {
            return;
        }
        int[] px = bar.pixels();
        out.add(new Sprite(HUD + "hotbar.png", 182, 22, px, null));
        RasterDraw sel = new RasterDraw(24, 23);
        f.hotbarSelection(sel, p, 3, 3);
        if (!sel.borrowed()) {
            out.add(new Sprite(HUD + "hotbar_selection.png", 24, 23, standOut(sel.pixels(), px[22 + 1]), null));
        }
        out.add(new Sprite(HUD + "hotbar_offhand_left.png", 29, 24, offhand(px, 0, 0), null));
        out.add(new Sprite(HUD + "hotbar_offhand_right.png", 29, 24, offhand(px, 160, 7), null));
    }

    private static int[] standOut(int[] sel, int ground) {
        double best = 0;
        for (int c : sel) {
            if ((c >>> 24) == 0xFF) {
                best = Math.max(best, Shapes.contrast(c, ground));
            }
        }
        if (best >= 3) {
            return sel;
        }
        int ink = Shapes.contrast(0xFFFFFFFF, ground) >= Shapes.contrast(0xFF000000, ground) ? 0xFFFFFFFF : 0xFF000000;
        int[] out = sel.clone();
        for (int i = 0; i < out.length; i++) {
            if ((out[i] >>> 24) != 0) {
                out[i] = out[i] & 0xFF000000 | ink & 0xFFFFFF;
            }
        }
        return out;
    }

    private static int[] offhand(int[] bar, int from, int at) {
        int[] out = new int[29 * 24];
        for (int y = 0; y < 22; y++) {
            System.arraycopy(bar, y * 182 + from, out, (y + 1) * 29 + at, 22);
        }
        return out;
    }

    private static void add(List<Sprite> out, String name, int w, int h, int scale, boolean nineSlice, Art art) {
        RasterDraw d = canvas(w, h, scale);
        art.draw(d);
        if (d.borrowed()) {
            return;
        }
        int[] px = d.pixels();
        String path = WIDGET + name + ".png";
        if (!nineSlice) {
            out.add(new Sprite(path, w, h, px, null, scale));
        } else if (scale == 1) {
            out.add(new Sprite(path, w, h, px, border(px, w, h)));
        } else {
            out.add(nineSlice(path, w, h, px, scale));
        }
    }

    static RasterDraw canvas(int w, int h, int scale) {
        return scale == 1 ? new RasterDraw(w, h) : new RasterDraw(w, h, scale, SPRITE_RAMP);
    }

    static Sprite nineSlice(String path, int w, int h, int[] px, int scale) {
        int tw = w * scale;
        int[] t = border(px, tw, h * scale);
        int left = -Math.floorDiv(-t[0], scale);
        int top = -Math.floorDiv(-t[1], scale);
        int right = -Math.floorDiv(-t[2], scale);
        int bottom = -Math.floorDiv(-t[3], scale);
        if (left + right >= w) {
            left = w / 2;
            right = w - 1 - left;
        }
        if (top + bottom >= h) {
            top = h / 2;
            bottom = h - 1 - top;
        }
        int ow = left + Math.min(w - left - right, SPRITE_MIDDLE) + right;
        int oh = top + Math.min(h - top - bottom, SPRITE_MIDDLE) + bottom;
        int keepX = (ow - right) * scale;
        int keepY = (oh - bottom) * scale;
        int cutX = (w - ow) * scale;
        int cutY = (h - oh) * scale;
        int ox = ow * scale;
        int[] out = new int[ox * oh * scale];
        for (int y = 0; y < oh * scale; y++) {
            int from = (y < keepY ? y : y + cutY) * tw;
            System.arraycopy(px, from, out, y * ox, keepX);
            System.arraycopy(px, from + keepX + cutX, out, y * ox + keepX, right * scale);
        }
        return new Sprite(path, ow, oh, out, new int[] {left, top, right, bottom}, scale);
    }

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

    public static int[] container(Theme theme, int w, int h, int[] src) {
        Repaint r = repaint(theme, w, h, src);
        return r == null ? null : r.out();
    }

    public static Sprite containerSprite(Theme theme, String path, int w, int h, int[] src) {
        Repaint r = repaint(theme, w, h, src);
        if (r == null) {
            return null;
        }
        FrameStyle f = theme.frame();
        if (!f.smooth()) {
            return new Sprite(path, w, h, r.out(), null);
        }
        int s = CONTAINER_SCALE;
        Palette p = theme.palette();
        RasterDraw hd = new RasterDraw(w, h, s, CONTAINER_RAMP);
        int[] box = r.box();
        // The panel fills the texture's box, so its soft shadow could only land in the corner cut-outs, where the
        // game draws it unblended (1.21.1: opaque black).
        f.panel(hd, p.with(Palette.Role.SHADOW, 0), box[0], box[1], box[2], box[3]);
        for (int i = 0; i < r.slots().size(); i += 2) {
            f.slot(hd, p, r.slots().get(i), r.slots().get(i + 1), false, false);
        }
        if (hd.borrowed()) {
            return new Sprite(path, w, h, r.out(), null);
        }
        int[] drawn = hd.pixels();
        int tw = w * s;
        int[] out = new int[tw * h * s];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                for (int sy = y * s; sy < (y + 1) * s; sy++) {
                    int row = sy * tw;
                    if (r.themed()[i]) {
                        System.arraycopy(drawn, row + x * s, out, row + x * s, s);
                    } else {
                        Arrays.fill(out, row + x * s, row + (x + 1) * s, r.out()[i]);
                    }
                }
            }
        }
        bleedEdges(out, tw, h * s);
        return new Sprite(path, w, h, out, null, s);
    }

    /**
     * Gives each clear texel next to a coloured one that neighbour's colour at alpha 0, so linear filtering across
     * an edge fades the edge's colour out instead of mixing in black.
     */
    private static void bleedEdges(int[] argb, int w, int h) {
        int[] src = argb.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((src[y * w + x] >>> 24) != 0) {
                    continue;
                }
                int best = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        int ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < w && ny < h && (src[ny * w + nx] >>> 24) > best >>> 24) {
                            best = src[ny * w + nx];
                        }
                    }
                }
                argb[y * w + x] = best & 0xFFFFFF;
            }
        }
    }

    private record Repaint(int[] out, boolean[] themed, int[] box, List<Integer> slots) {
    }

    private static Repaint repaint(Theme theme, int w, int h, int[] src) {
        int seed = w < SLOT || h < SLOT || h > 256 ? -1 : src[4 * w + 4] == FACE ? 4
                : src[4 * w + 4] == SLOT_LIGHT && src[5 * w + 5] == FACE ? 5 : -1;
        if (seed < 0) {
            return null;
        }
        boolean[] inside = new boolean[w * h];
        int[] box = flood(src, w, h, seed, seed, inside);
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
        boolean[] themed = new boolean[w * h];
        for (int y = by; y < by + bh; y++) {
            for (int x = bx; x < bx + bw; x++) {
                int i = y * w + x;
                int c = src[i];
                int edge = Math.min(Math.min(x - bx, y - by), Math.min(bx + bw - 1 - x, by + bh - 1 - y));
                if (!inside[i]) {
                    themed[i] = (c >>> 24) == 0 && edge < RIM;
                    out[i] = themed[i] ? face[i] : c;
                } else if (edge < RIM || c == FACE) {
                    out[i] = face[i];
                    themed[i] = true;
                } else if (grey(c)) {
                    out[i] = ramp(ramp, c);
                }
            }
        }
        RasterDraw slots = new RasterDraw(w, h, out);
        List<Integer> corners = new ArrayList<>();
        for (int y = by; y <= by + bh - SLOT; y++) {
            for (int x = bx; x <= bx + bw - SLOT; x++) {
                if (isSlot(src, w, x, y)) {
                    for (int sy = y; sy < y + SLOT; sy++) {
                        System.arraycopy(face, sy * w + x, out, sy * w + x, SLOT);
                        Arrays.fill(themed, sy * w + x, sy * w + x + SLOT, true);
                    }
                    f.slot(slots, p, x, y, false, false);
                    keepColours(src, out, themed, w, x, y, bx, by, bw, bh);
                    corners.add(x);
                    corners.add(y);
                }
            }
        }
        if (slots.borrowed()) {
            return null;
        }
        darkenSearchField(src, out, w, h);
        return new Repaint(out, themed, new int[] {bx, by, bw, bh}, corners);
    }

    private static final int[] SEARCH_FIELD = {81, 5, 88, 10};

    private static void darkenSearchField(int[] src, int[] out, int w, int h) {
        int x0 = SEARCH_FIELD[0];
        int y0 = SEARCH_FIELD[1];
        int fw = SEARCH_FIELD[2];
        int fh = SEARCH_FIELD[3];
        if (w < x0 + fw || h < y0 + fh) {
            return;
        }
        for (int x = x0; x < x0 + fw; x++) {
            if (src[(y0 - 1) * w + x] != 0xFF555555 || src[y0 * w + x] != SLOT_FACE || src[(y0 + fh) * w + x] != SLOT_LIGHT) {
                return;
            }
        }
        int ground = out[y0 * w + x0];
        float t = 0F;
        while (t < 1F && Shapes.contrast(0xFFFFFFFF, Shapes.mix(ground, 0xFF000000, t)) < 4.5) {
            t += 0.05F;
        }
        for (int y = y0; y < y0 + fh; y++) {
            for (int x = x0; x < x0 + fw; x++) {
                if (src[y * w + x] == SLOT_FACE) {
                    out[y * w + x] = Shapes.mix(out[y * w + x], 0xFF000000, Math.min(1F, t));
                }
            }
        }
    }

    public static int[] onPanel(Theme theme, String path, int w, int h, int[] src) {
        if (w < 1 || h < 1 || h > 256) {
            return null;
        }
        if (isHandle(path)) {
            src = unHover(src);
        }
        boolean[] ground = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        int edge = 0;
        int opaque = 0;
        boolean shape = isShape(path);
        boolean frame = isRecipeFrame(path);
        boolean icon = path.contains("/recipe_book/") && path.contains("filter_");
        for (int i = 0; i < w * h; i++) {
            int x = i % w;
            int y = i / w;
            boolean border = x == 0 || y == 0 || x == w - 1 || y == h - 1;
            if (border) {
                edge++;
                opaque += (src[i] >>> 24) != 0 ? 1 : 0;
            }
            if ((border || frame || shape && touchesClear(src, w, h, x, y)) && isGround(src, w, h, i) && (!icon || isLevel(src[i]))) {
                ground[i] = true;
                stack[top++] = i;
            }
        }
        if (top == 0 || !shape && opaque * 2 <= edge) {
            return null;
        }
        while (top > 0) {
            int i = stack[--top];
            int x = i % w;
            int y = i / w;
            int[] next = {x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, y > 0 ? i - w : -1, y < h - 1 ? i + w : -1};
            for (int n : next) {
                if (n >= 0 && !ground[n] && isGround(src, w, h, n) && (!icon || isLevel(src[n]))) {
                    ground[n] = true;
                    stack[top++] = n;
                }
            }
        }
        FrameStyle f = theme.frame();
        Palette p = theme.palette();
        RasterDraw panel = new RasterDraw(FACE_PROBE, FACE_PROBE);
        f.panel(panel, p, 0, 0, FACE_PROBE, FACE_PROBE);
        if (panel.borrowed()) {
            return null;
        }
        int face = panel.pixels()[FACE_PROBE / 2 * FACE_PROBE + FACE_PROBE / 2];
        int light = p.frameLight();
        if (isProgress(path) && Shapes.luminance(p.text()) > Shapes.luminance(light)) {
            light = p.text();
        }
        int[] ramp = isHandle(path) ? handleRamp(p, path)
                : new int[] {0xFF000000, p.wellEdge(), p.frameDark(), p.well(), face, light};
        int[] out = src.clone();
        for (int i = 0; i < out.length; i++) {
            if (ground[i]) {
                out[i] = ramp(ramp, src[i]);
            }
        }
        if (frame && path.contains("_uncraftable")) {
            liftRed(out, src, ground, ramp(ramp, 0xFFCCCCCC));
        }
        return out;
    }

    private static void liftRed(int[] out, int[] src, boolean[] ground, int rim) {
        int ring = 0;
        int most = 0;
        Map<Integer, Integer> count = new HashMap<>();
        for (int i = 0; i < src.length; i++) {
            if (!ground[i] && coloured(src[i]) && count.merge(src[i], 1, Integer::sum) > most) {
                most = count.get(src[i]);
                ring = src[i];
            }
        }
        if (most == 0 || Shapes.contrast(ring, rim) >= 3) {
            return;
        }
        int toward = Shapes.contrast(0xFFFFFFFF, rim) >= Shapes.contrast(0xFF000000, rim) ? 0xFFFFFFFF : 0xFF000000;
        float t = 0F;
        while (t < 1F && Shapes.contrast(Shapes.mix(ring, toward, t), rim) < 3) {
            t += 0.05F;
        }
        for (int i = 0; i < out.length; i++) {
            if (!ground[i] && coloured(src[i])) {
                out[i] = src[i] & 0xFF000000 | Shapes.mix(src[i], toward, Math.min(1F, t)) & 0xFFFFFF;
            }
        }
    }

    static boolean isHandle(String path) {
        return path.contains("/scroller") || path.contains("/beacon/button")
                || path.endsWith("/cartography_table/locked.png")
                || path.contains("/advancements/tab_") && !path.endsWith("_selected.png")
                || path.contains("/recipe_book/filter_") || path.contains("/recipe_book/furnace_filter_")
                || path.contains("/recipe_book/page_") || path.endsWith("/recipe_book/tab.png")
                || path.contains("/creative_inventory/tab_") && path.contains("_unselected_");
    }

    static int[] handleRamp(Palette p, String path) {
        String state = path.replace("filter_disabled", "filter_off");
        int face = state.contains("_disabled") ? p.disabled() : state.contains("_highlighted") ? p.raisedHover() : p.raised();
        int dark = Shapes.mix(face, 0xFF000000, 0.45F);
        int light = Shapes.mix(face, 0xFFFFFFFF, 0.35F);
        return new int[] {0xFF000000, Shapes.mix(dark, 0xFF000000, 0.3F), dark, Shapes.mix(dark, face, 0.5F), face, light};
    }

    static boolean isShape(String path) {
        return path.contains("/advancements/") || path.contains("/recipe_book/tab") || path.contains("/recipe_book/page_")
                || path.contains("/creative_inventory/tab_");
    }

    static boolean isRecipeFrame(String path) {
        return path.contains("/recipe_book/slot_");
    }

    private static boolean isLevel(int c) {
        for (int level : LEVELS) {
            if ((c & 0xFF) == level) {
                return true;
            }
        }
        return false;
    }

    private static int[] unHover(int[] src) {
        int[] out = src.clone();
        for (int i = 0; i < out.length; i++) {
            int a = out[i] & 0xFF000000;
            int grey = switch (out[i] & 0xFFFFFF) {
                case 0x8892C9 -> 0x8B8B8B;
                case 0xAFB6DA -> 0xC6C6C6;
                case 0x343E75 -> 0x373737;
                case 0x00073E, 0x444964 -> 0x000000;
                default -> -1;
            };
            if (a != 0 && grey >= 0) {
                out[i] = a | grey;
            }
        }
        return out;
    }

    private static boolean touchesClear(int[] src, int w, int h, int x, int y) {
        return x > 0 && (src[y * w + x - 1] >>> 24) == 0 || x < w - 1 && (src[y * w + x + 1] >>> 24) == 0
                || y > 0 && (src[(y - 1) * w + x] >>> 24) == 0 || y < h - 1 && (src[(y + 1) * w + x] >>> 24) == 0;
    }

    static boolean isProgress(String path) {
        return path.endsWith("/burn_progress.png") || path.endsWith("/brew_progress.png")
                || path.endsWith("/bubbles.png");
    }

    private static boolean isGround(int[] src, int w, int h, int i) {
        int c = src[i];
        if (!grey(c)) {
            return false;
        }
        if ((c & 0xFFFFFF) != 0xFFFFFF) {
            return true;
        }
        int x = i % w;
        int y = i / w;
        if (whiteRun(src, w, h, x, y, 1, 0) * 2 >= w || whiteRun(src, w, h, x, y, 0, 1) * 2 >= h) {
            return true;
        }
        return !(x > 0 && coloured(src[i - 1]) || x < w - 1 && coloured(src[i + 1])
                || y > 0 && coloured(src[i - w]) || y < h - 1 && coloured(src[i + w]));
    }

    private static int whiteRun(int[] src, int w, int h, int x, int y, int dx, int dy) {
        int n = 1;
        for (int a = x + dx, b = y + dy; a < w && b < h && white(src[b * w + a]); a += dx, b += dy) {
            n++;
        }
        for (int a = x - dx, b = y - dy; a >= 0 && b >= 0 && white(src[b * w + a]); a -= dx, b -= dy) {
            n++;
        }
        return n;
    }

    private static boolean white(int c) {
        return (c >>> 24) != 0 && (c & 0xFFFFFF) == 0xFFFFFF;
    }

    private static boolean coloured(int c) {
        return (c >>> 24) != 0 && !grey(c);
    }

    private static final int FACE_PROBE = 32;

    private static void keepColours(int[] src, int[] out, boolean[] themed, int w, int x, int y, int bx, int by, int bw,
                                    int bh) {
        for (int sy = y; sy < y + SLOT; sy++) {
            for (int sx = x; sx < x + SLOT; sx++) {
                int i = sy * w + sx;
                int edge = Math.min(Math.min(sx - bx, sy - by), Math.min(bx + bw - 1 - sx, by + bh - 1 - sy));
                if (edge >= RIM && !grey(src[i])) {
                    out[i] = src[i];
                    themed[i] = false;
                }
            }
        }
    }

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

    private static boolean gameButton(int[] src, boolean red) {
        for (int c : src) {
            if ((c >>> 24) == 0 || grey(c)) {
                continue;
            }
            int rgb = c & 0xFFFFFF;
            boolean blue = rgb == 0x8892C9 || rgb == 0x00031E || rgb == 0x5F647F || rgb == 0x444964;
            boolean redish = red && (c >> 16 & 0xFF) > (c >> 8 & 0xFF) && (c >> 16 & 0xFF) > (c & 0xFF);
            if (!blue && !redish) {
                return false;
            }
        }
        return true;
    }

    private static boolean grey(int c) {
        int r = c >> 16 & 0xFF;
        return (c >>> 24) != 0 && r == (c >> 8 & 0xFF) && r == (c & 0xFF);
    }

    private static final int[] LEVELS = {0x00, 0x37, 0x55, 0x8B, 0xC6, 0xFF};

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
