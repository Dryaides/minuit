package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.FrameStyle;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.Theme;

import java.util.ArrayList;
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
     * {@code textures/}, the creative inventory's three tab backgrounds among them. Books keep the game's look.
     */
    public static final List<String> CONTAINERS = List.of(
            "inventory", "generic_54", "dispenser", "crafting_table", "furnace", "blast_furnace", "smoker", "hopper",
            "shulker_box", "brewing_stand", "enchanting_table", "anvil", "smithing", "grindstone", "stonecutter", "loom",
            "cartography_table", "crafter", "beacon", "villager", "horse", "creative_inventory/tab_items",
            "creative_inventory/tab_inventory", "creative_inventory/tab_item_search").stream()
            .map(name -> "gui/container/" + name + ".png").toList();

    /** The recipe book's panel, drawn one pixel in from the texture's corner; {@link #container} repaints it. */
    public static final String RECIPE_BOOK = "gui/recipe_book.png";

    /**
     * The sprites of the recipe book (its tabs, filter buttons, page arrows and the frames behind each recipe) and of
     * the creative inventory (its tabs and scroller), by path under {@code textures/}, the same names in 1.21.1 and
     * 26.x; {@link #onPanel} draws them. A recipe frame keeps its red when the recipe cannot be made, and the filter
     * keeps its green while it shows only what can be made. The recipe popup is {@link #RECIPE_OVERLAYS}.
     */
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

    /**
     * The game's small sprites drawn over a repainted container panel (progress arrows, flames, bubbles, error
     * crosses, scrollers, trade arrows, beacon buttons, the recipe book button), by path under {@code textures/},
     * the names of 1.21.1 and 26.x together; the port reads the ones its game has. Most were cut from the old
     * container texture and keep its grey face as an opaque ground, so they follow the panel through
     * {@link #onPanel}. The cartography maps are drawings and keep the game's look.
     */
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

    /** The advancement screen's window, a panel round the map's hole that {@link #container} repaints. */
    public static final String ADVANCEMENT_WINDOW = "gui/advancements/window.png";

    /**
     * The advancement screen's tabs (each side, each place along it, selected or not) and its task, goal and challenge
     * frames, by path under {@code textures/}. They are cut from the window's greys, so they go through
     * {@link #onPanel} as the container sprites do; a gold frame keeps its gold. The title box and the obtained and
     * unobtained boxes carry their meaning in colour and keep the game's look.
     */
    public static final List<String> ADVANCEMENT_SPRITES = advancementSprites();

    /**
     * The boss bar colours of the game, whose {@code boss_bar/<colour>_progress} sprite gives {@link #bossBar} its
     * fill colour. The notch overlays are drawn over the bar unchanged.
     */
    public static final List<String> BOSS_BAR_COLOURS = List.of("pink", "blue", "red", "green", "yellow", "purple",
            "white");

    /**
     * The see-through grounds of the menus, by path under {@code textures/}, the same names and sizes in 1.21.1 and
     * 26.x: the tint laid over the panorama or the blurred world behind the options screens (out of a world and in
     * one), the darker one under their lists, and the header and footer separators. {@link #menuGround} draws them.
     */
    public static final List<String> MENU_GROUNDS = List.of("menu_background", "inworld_menu_background",
            "menu_list_background", "inworld_menu_list_background", "header_separator", "footer_separator",
            "inworld_header_separator", "inworld_footer_separator").stream().map(name -> "gui/" + name + ".png").toList();

    /**
     * The recipe book's popup of a recipe's variants ({@code overlay_recipe}, a nine-slice panel) and the buttons in
     * it, one per variant (crafting or furnace, lit, and red when the ingredients are missing). {@link #overlay}
     * draws them.
     */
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

    /** The size of the game's own {@code overlay_recipe}. */
    private static final int OVERLAY_W = 32;
    private static final int OVERLAY_H = 32;

    /**
     * The nine-slice border the game gives {@code overlay_recipe} at its own size, or null: another size is a
     * player's pack texture, whose border the pack's own .mcmeta keeps (none is written here).
     */
    public static int[] overlayBorder(String path, int w, int h) {
        return path.endsWith("/overlay_recipe.png") && w == OVERLAY_W && h == OVERLAY_H ? new int[] {4, 4, 4, 4} : null;
    }

    /**
     * A menu ground ({@link #MENU_GROUNDS}) in {@code theme}, or null to keep the game's. The game's grounds are black
     * at some opacity; the theme's face (the list's in its well colour) takes their place, darkened and made more
     * opaque in steps until the game's white text on it reads at 4.5 to 1 over a bright world, as the chat box does.
     * A separator's light line takes the theme's light edge and its dark line the theme's well edge, at the game's
     * opacity. A ground with other colours than black and white (a player's pack) keeps its look.
     */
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

    /**
     * {@code c} at the lowest opacity from {@code alpha} up, darkened by at most twelve steps, under which white
     * text over the bright world of {@link WholeGame#underWhite} reads at 4.5 to 1 (4.6 kept for the game's 8-bit blend); opaque black when none does.
     */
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

    /**
     * A recipe popup sprite ({@link #RECIPE_OVERLAYS}) in {@code theme}, or null to keep the game's. The popup is a
     * panel and goes along the panel's ramp ({@link #onPanel}). A variant's button is raised in the game's greys
     * with its grid in slot dark: outline black, bevels and grid from the theme's button, its face the theme's
     * button face (its hover when lit). The red face of a variant whose ingredients are missing stays, as the red
     * recipe frames do, and the game's hover blues are taken back to the greys they tint first.
     */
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

    /** The path of the boss bar sprite of {@code colour}, {@code part} being progress or background. */
    public static String bossBarPath(String colour, String part) {
        return "gui/sprites/boss_bar/" + colour + "_" + part + ".png";
    }

    /**
     * The two boss bar sprites of one colour in {@code theme}, background then progress, or null to keep the game's:
     * the theme's {@link FrameStyle#bar} empty and full, filled with the colour the game's progress sprite
     * ({@code src}) holds at its middle, so a pink dragon bar stays pink. The game draws the progress sprite clipped
     * over the background as the boss loses health. A sprite other than the game's 182 by 5 (a high-resolution pack)
     * keeps the game's look.
     */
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
        hud(out, f, p);
        return out.isEmpty() || !out.get(0).path().endsWith("/button.png") ? List.of() : out;
    }

    private interface Art {
        void draw(RasterDraw d);
    }

    /**
     * The HUD's hotbar sprites, at the game's sizes and with its items where the game puts them: the bar (items 3 px
     * into each 20 px cell), the selection frame (its corner 4 px up and left of the held item) and the offhand
     * slot on either side (the item 3 px in from the slot's outer side, 4 px down from the sprite's top row).
     */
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

    /**
     * The selection frame recoloured when none of the theme's own inks stands out on the bar's ground {@code ground}
     * (best contrast under 3 to 1): its pixels take white or black, whichever stands out more.
     */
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

    /** The bar's 22 px cell from column {@code from} on its own, put at column {@code at}, row 1 of a 29 by 24 sprite. */
    private static int[] offhand(int[] bar, int from, int at) {
        int[] out = new int[29 * 24];
        for (int y = 0; y < 22; y++) {
            System.arraycopy(bar, y * 182 + from, out, (y + 1) * 29 + at, 22);
        }
        return out;
    }

    private static void add(List<Sprite> out, String name, int w, int h, boolean nineSlice, Art art) {
        addAt(out, WIDGET + name + ".png", w, h, nineSlice, art);
    }

    private static void addAt(List<Sprite> out, String path, int w, int h, boolean nineSlice, Art art) {
        RasterDraw d = new RasterDraw(w, h);
        art.draw(d);
        if (d.borrowed()) {
            return;
        }
        int[] px = d.pixels();
        out.add(new Sprite(path, w, h, px, nineSlice ? border(px, w, h) : null));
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
     * texture's top left (its face the game's grey at 4, 4, or at 5, 5 under the white bevel corner of the recipe book's) is drawn again by the theme's {@link FrameStyle#panel},
     * each slot well found in it by the theme's {@link FrameStyle#slot}; the other greys inside it (wells of other
     * sizes, the arrow and flame backs, the player's black box) move along a ramp from the game's tones to the
     * palette's. Coloured pixels, transparent holes inside the rim (the advancement window's map) and everything
     * outside the panel stay as loaded. Textures of a high-resolution pack (taller than 256) and panels in another look
     * than the game's keep the game's art.
     */
    public static int[] container(Theme theme, int w, int h, int[] src) {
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
        if (slots.borrowed()) {
            return null;
        }
        darkenSearchField(src, out, w, h);
        return out;
    }

    /** The creative search field in the game's tab texture: its inner face, 88 by 10 from 81, 5, under a shadow row. */
    private static final int[] SEARCH_FIELD = {81, 5, 88, 10};

    /**
     * The creative search tab's field, where the game writes the search in white, darkened until white reads on it
     * at 4.5 to 1 as the chat input's ground is. Other textures, and a field in another look than the game's, are left.
     */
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

    /**
     * A sprite the game draws over a container panel ({@link #PANEL_SPRITES}) in {@code theme}, or null to keep the
     * game's. Only its ground moves: the greys joined to the sprite's edge through greys, which the game cut from its
     * grey panel (the face behind an arrow or a flame, a button's bevel, an error cross's track), go along the same
     * ramp as the panel's ({@link #container}). The drawing stays as the game drew it: coloured pixels, transparent
     * ones, greys enclosed by colour or transparency, and a white pixel touching a colour off a bevel line (the white
     * core of a flame). A progress fill ({@link #isProgress}) takes for white the lighter of the theme's text and
     * light, so it stands out from the well-coloured track it fills. A sprite with no ground, one whose edge is
     * mostly transparent (a shape drawn on its own, such as the villager's trade arrow, unless {@link #isShape}) or
     * one taller than 256 (a high-resolution pack) keeps its look.
     */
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

    /**
     * The red of a recipe that cannot be made, moved toward white or black, its shading kept, until its ring stands
     * 3 to 1 from {@code rim}, the light grey ring of a recipe that can be made in the same look (the game's CCCCCC
     * carried along the ramp). The game's red already does on a light panel; on a dark one it would sink into the well.
     */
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

    /**
     * A small raised widget the game paints in its button greys: the scrollers of the villager, stonecutter, loom and
     * creative screens, the beacon's buttons, the cartography table's lock, the recipe book's filter buttons and page
     * arrows, and the tabs not selected of the advancement screen, the recipe book and the creative inventory (the
     * theme's own {@link FrameStyle#tab} draws those as raised buttons). Ground greys of these are a button, not
     * panel, so they take {@link #handleRamp}.
     */
    static boolean isHandle(String path) {
        return path.contains("/scroller") || path.contains("/beacon/button")
                || path.endsWith("/cartography_table/locked.png")
                || path.contains("/advancements/tab_") && !path.endsWith("_selected.png")
                || path.contains("/recipe_book/filter_") || path.contains("/recipe_book/furnace_filter_")
                || path.contains("/recipe_book/page_") || path.endsWith("/recipe_book/tab.png")
                || path.contains("/creative_inventory/tab_") && path.contains("_unselected_");
    }

    /**
     * The ramp of a handle: black outline kept, then the theme's button face ({@code raised}, its hover when lit,
     * {@code disabled} when off) between a dark edge and a light edge mixed from it, as a raised button's bevel. A
     * recipe filter turned off is a button like any other, not a disabled one.
     */
    static int[] handleRamp(Palette p, String path) {
        String state = path.replace("filter_disabled", "filter_off");
        int face = state.contains("_disabled") ? p.disabled() : state.contains("_highlighted") ? p.raisedHover() : p.raised();
        int dark = Shapes.mix(face, 0xFF000000, 0.45F);
        int light = Shapes.mix(face, 0xFFFFFFFF, 0.35F);
        return new int[] {0xFF000000, Shapes.mix(dark, 0xFF000000, 0.3F), dark, Shapes.mix(dark, face, 0.5F), face, light};
    }

    /**
     * A sprite cut out on its own from the game's greys, the advancement tabs and frames: its ground starts at every
     * grey next to a transparent pixel as well as at its edge, and a mostly transparent edge does not keep it.
     */
    static boolean isShape(String path) {
        return path.contains("/advancements/") || path.contains("/recipe_book/tab") || path.contains("/recipe_book/page_")
                || path.contains("/creative_inventory/tab_");
    }

    /**
     * The frame behind one recipe of the book: every grey of it is ground, since the red ring of a recipe that cannot
     * be made encloses its well. The red stays, so the two kinds still read apart.
     */
    static boolean isRecipeFrame(String path) {
        return path.contains("/recipe_book/slot_");
    }

    /**
     * One of the game's own panel and button greys ({@link #LEVELS}). A recipe filter button's ground holds only
     * those, so the grey furnace drawn on it keeps its look.
     */
    private static boolean isLevel(int c) {
        for (int level : LEVELS) {
            if ((c & 0xFF) == level) {
                return true;
            }
        }
        return false;
    }

    /**
     * The game's hover blues on its button greys (a lit filter button or page arrow) taken back to the greys they
     * tint, so the handle's own hover face replaces them: 8892C9 over the face, AFB6DA over its light grey, 343E75
     * over the shadow, 00073E and 444964 over the black outline.
     */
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

    /** A sprite the game draws clipped over an empty track of the container texture as a process goes on. */
    static boolean isProgress(String path) {
        return path.endsWith("/burn_progress.png") || path.endsWith("/brew_progress.png")
                || path.endsWith("/bubbles.png");
    }

    /**
     * A grey of the panel behind a sprite's drawing: any grey but a white that touches a colour, unless that white lies
     * on a line across half the sprite or more (a button's bevel beside the recipe book), which is ground again.
     */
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

    /** The length of the line of white pixels through x, y along dx, dy. */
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

    /** The side of the panel drawn to read the theme's face colour at its middle. */
    private static final int FACE_PROBE = 32;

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

    /** Whether every opaque pixel of a popup button is one of the game's: a grey, a hover blue, or (disabled) a red. */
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
