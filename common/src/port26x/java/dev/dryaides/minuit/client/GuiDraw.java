package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.EntityView;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.RichText;
import dev.dryaides.minuit.Span;
import dev.dryaides.minuit.SpriteIcon;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.Tip;
import dev.dryaides.minuit.internal.GuiPart;
import dev.dryaides.minuit.internal.ItemTipLines;
import dev.dryaides.minuit.internal.NineSlice;
import dev.dryaides.minuit.internal.PartTable;
import dev.dryaides.minuit.port.mc.EntityDraw;
import dev.dryaides.minuit.port.mc.GameIds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link Draw} over the game's renderer, and the only class of the kit that calls
 * {@code GuiGraphicsExtractor}. Every call has the same descriptor in the 26.1.2 and 26.2 jars, so
 * one source tree ships both versions.
 *
 * <p>Client only. Never reachable from a class a dedicated server loads.
 */
public final class GuiDraw extends Draw {

    private static final java.util.Map<String, ItemStack> ITEMS = new java.util.concurrent.ConcurrentHashMap<>();

    private final GuiGraphicsExtractor g;
    private final Font font;

    public GuiDraw(GuiGraphicsExtractor g) {
        this.g = g;
        this.font = Minecraft.getInstance().font;
    }

    /**
     * The game's draw context under this Draw, for drawing minuit has no op for yet. Version-specific: the type
     * changes between Minecraft versions and only exists in the matching port, so code calling it is
     * per-version code; null on a Draw that only measures text.
     */
    @dev.dryaides.minuit.Incubating
    public GuiGraphicsExtractor game() {
        return this.g;
    }

    /** Measures text only: for tooltip parts the game sizes before it hands them a renderer. */
    static GuiDraw measure() {
        return new GuiDraw(null);
    }

    public int guiWidth() {
        return this.g.guiWidth();
    }

    public int guiHeight() {
        return this.g.guiHeight();
    }

    @Override
    public void item(String itemId, int x, int y) {
        item(ItemView.of(itemId), x, y);
    }

    /**
     * A stack of this id, shared, or null while the game cannot make one yet. Items get their components when a
     * world's registries load: before that (title screen, mod list), {@code new ItemStack} throws "Components not
     * bound yet". That failure is not cached, so the real item shows once a world is loaded.
     */
    private static ItemStack byId(String itemId) {
        ItemStack known = ITEMS.get(itemId);
        if (known != null) {
            return known;
        }
        ItemStack made;
        try {
            Identifier parsed = GameIds.id(itemId);
            made = parsed == null ? ItemStack.EMPTY
                    : GameIds.ITEMS.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
        } catch (RuntimeException notBoundYet) {
            return null;
        }
        ITEMS.put(itemId, made);
        return made;
    }

    /** The view's own stack, else one of its id with its count; null while no world is loaded. */
    static ItemStack stack(ItemView item) {
        if (item.stack() instanceof ItemStack own) {
            return own;
        }
        ItemStack shared = byId(item.id());
        return shared == null || item.count() == 1 || shared.isEmpty() ? shared : shared.copyWithCount(item.count());
    }

    @Override
    public void item(ItemView item, int x, int y) {
        ItemStack stack = stack(item);
        if (stack == null) {
            // no world yet: the library's stand-in rather than a crash
            super.item(item, x, y);
        } else if (!stack.isEmpty() && itemShown()) {
            this.g.item(stack, x, y);
        }
    }

    @Override
    public void itemDecorations(ItemView item, int x, int y) {
        ItemStack stack = stack(item);
        if (stack != null && !stack.isEmpty() && itemShown()) {
            this.g.itemDecorations(this.font, stack, x, y);
        }
    }

    @Override
    public void itemDecorations(ItemView item, int x, int y, String count) {
        ItemStack stack = stack(item);
        if (stack != null && !stack.isEmpty() && itemShown()) {
            // an empty string hides the count: the game draws its own for a null one
            this.g.itemDecorations(this.font, stack, x, y, count == null ? "" : count);
        }
    }

    @Override
    public boolean itemTooltip(ItemView item, int mx, int my) {
        ItemStack stack = stack(item);
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        this.g.setTooltipForNextFrame(this.font, stack, screenX(mx), screenY(my));
        return true;
    }

    /** The game's item tooltip lines, colours and formats kept; null when all are blank. */
    @Override
    public List<List<Span>> itemTip(ItemView item) {
        ItemStack stack = stack(item);
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ItemTipLines out = new ItemTipLines();
        for (Component line : net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(), stack)) {
            out.line();
            line.visit((style, text) -> {
                net.minecraft.network.chat.TextColor c = style.getColor();
                out.run(text, c == null ? ItemTipLines.NO_COLOR : c.getValue(), style.isBold(), style.isItalic(),
                        style.isUnderlined(), style.isStrikethrough(), style.isObfuscated());
                return java.util.Optional.empty();
            }, Style.EMPTY);
        }
        return out.lines();
    }

    /** The game places the tip on screen; {@code area} is not used here. */
    @Override
    public boolean tip(Tip tip, int mx, int my, Theme theme, Box area) {
        return TipPipe.queue(this.g, this.font, tip, screenX(mx), screenY(my), theme);
    }

    /** Through the atlas, so a sprite of any pixel size fills the box and an animated one moves. */
    @Override
    public void sprite(String atlas, String sprite, int x, int y, int w, int h, float alpha) {
        spriteTinted(atlas, sprite, x, y, w, h, white(alpha));
    }

    @Override
    public void spriteTinted(String atlas, String sprite, int x, int y, int w, int h, int argb) {
        Identifier id = GameIds.id(sprite);
        Identifier atlasId = GameIds.id(atlas);
        if (id == null || atlasId == null) {
            return;
        }
        if (SpriteIcon.GUI.equals(atlas)) {
            this.g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, faded(argb));
            return;
        }
        TextureAtlas sheet;
        try {
            sheet = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(atlasId);
        } catch (IllegalArgumentException ex) {
            if (UNKNOWN_ATLASES.add(atlas)) {
                LOG.warn("minuit: no atlas {} in this game version, its sprites draw nothing", atlas);
            }
            return;
        }
        this.g.blitSprite(RenderPipelines.GUI_TEXTURED, sheet.getSprite(id), x, y, w, h, faded(argb));
    }

    /** Keyed by the atlas definition id (minecraft:items); AtlasManager.get wants the sheet texture id instead. */
    private static final java.util.Set<String> UNKNOWN_ATLASES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("minuit");

    /** Through the GUI atlas, whose .mcmeta nine-slices the sprite, or a texture cut in nine; resource packs restyle both. */
    @Override
    public boolean guiPart(GuiPart part, int x, int y, int w, int h, float alpha) {
        PartTable.Art art = PartTable.ATLAS.resolve(part);
        if (!(art instanceof PartTable.Sprite sprite)) {
            return NineSlice.draw(this, art, x, y, w, h, alpha);
        }
        Identifier id = GameIds.id(sprite.id());
        if (id == null) {
            return false;
        }
        this.g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, faded(alpha));
        return true;
    }

    @Override
    public boolean entity(EntityView view, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        return EntityDraw.draw(this.g, view, x0, y0, x1, y1, yaw, pitch);
    }

    private static Style style(int color, int style) {
        return Style.EMPTY.withColor(color & 0xFFFFFF)
                .withBold((style & RichText.BOLD) != 0)
                .withItalic((style & RichText.ITALIC) != 0)
                .withUnderlined((style & RichText.UNDERLINE) != 0)
                .withStrikethrough((style & RichText.STRIKE) != 0)
                .withObfuscated((style & RichText.OBFUSCATED) != 0);
    }

    @Override
    protected void styledString(String text, int x, int y, int argb, int style) {
        this.g.text(this.font, Component.literal(text).setStyle(style(argb, style)), x, y, argb, false);
    }

    @Override
    public int styledWidth(String text, int style) {
        return this.font.width(Component.literal(text).setStyle(style(0, style)));
    }

    @Override
    protected void rect(int x0, int y0, int x1, int y1, int argb) {
        this.g.fill(x0, y0, x1, y1, argb);
    }

    @Override
    protected void rects(int[] rects, int count) {
        if (count < 2 || !TileBatch.fills(this.g, rects, count)) {
            super.rects(rects, count);
        }
    }

    @Override
    protected void shaded(int x0, int y0, int x1, int y1, int topLeft, int topRight, int bottomLeft,
                          int bottomRight) {
        if (topLeft != bottomLeft || topRight != bottomRight) {
            // a two-triangle quad is not bilinear across four corners: keep core's column bands
            super.shaded(x0, y0, x1, y1, topLeft, topRight, bottomLeft, bottomRight);
            return;
        }
        // fillGradient only blends top to bottom; a quarter turn lays its top along the left edge
        this.g.pose().pushMatrix();
        this.g.pose().translate(x0, y1);
        this.g.pose().rotate((float) (-Math.PI / 2));
        this.g.fillGradient(0, 0, y1 - y0, x1 - x0, topLeft, topRight);
        this.g.pose().popMatrix();
    }

    @Override
    protected void vertical(int x0, int y0, int x1, int y1, int top, int bottom) {
        this.g.fillGradient(x0, y0, x1, y1, top, bottom);
    }

    @Override
    protected void string(String text, int x, int y, int argb) {
        this.g.text(this.font, text, x, y, argb, false);
    }

    @Override
    public int width(String text) {
        return this.font.width(text);
    }

    @Override
    public String cut(String text, int maxWidth) {
        return this.font.plainSubstrByWidth(text, maxWidth);
    }

    private static int white(float alpha) {
        return (Math.round(Math.clamp(alpha, 0F, 1F) * 255F) << 24) | 0xFFFFFF;
    }

    @Override
    public boolean hasTexture(String texture) {
        return ThemeReload.hasTexture(texture);
    }

    @Override
    public void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH, float alpha) {
        Identifier id = GameIds.id(texture);
        if (id != null) {
            this.g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, texW, texH, white(faded(alpha)));
        }
    }

    @Override
    public void image(String texture, int x, int y, int w, int h, int texW, int texH, float alpha) {
        Identifier id = GameIds.id(texture);
        if (id != null) {
            this.g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0F, 0F, w, h, texW, texH, texW, texH, white(faded(alpha)));
        }
    }

    @Override
    public void blitRegion(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, float alpha) {
        blitTinted(texture, x, y, w, h, u, v, regionW, regionH, texW, texH, white(alpha));
    }

    @Override
    public void blitTinted(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, int argb) {
        Identifier id = GameIds.id(texture);
        if (id != null) {
            this.g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, regionW, regionH, texW, texH, faded(argb));
        }
    }

    @Override
    public void blitTintedTiles(String texture, int[] boxes, int count, int texW, int texH, int argb) {
        Identifier id = GameIds.id(texture);
        if (id == null || count > 1 && TileBatch.add(this.g, id, boxes, count, texW, texH, faded(argb))) {
            return;
        }
        super.blitTintedTiles(texture, boxes, count, texW, texH, argb);
    }

    @Override
    public boolean tints() {
        return true;
    }

    @Override
    public int guiScale() {
        return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
    }

    /** A stratum up: what comes next covers the items the game drew in between. */
    @Override
    public void nextLayer() {
        this.g.nextStratum();
    }

    @Override
    protected void pushPose(float x, float y, float scale) {
        this.g.pose().pushMatrix();
        this.g.pose().translate(x, y);
        this.g.pose().scale(scale, scale);
    }

    @Override
    protected void popPose() {
        this.g.pose().popMatrix();
    }

    @Override
    public void scissor(int x0, int y0, int x1, int y1) {
        this.g.enableScissor(x0, y0, x1, y1);
    }

    @Override
    public void endScissor() {
        this.g.disableScissor();
    }

    @Override
    public void tooltip(List<String> lines, int x, int y) {
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            // The first line names the thing, the rest is said about it.
            Component line = Component.literal(lines.get(i))
                    .withStyle(i == 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY);
            wrapped.addAll(this.font.split(line, TOOLTIP_WIDTH));
        }
        this.g.setTooltipForNextFrame(this.font, wrapped, screenX(x), screenY(y));
    }
}
