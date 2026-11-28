package dev.dryaides.minuit.draw;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.MotionStyle;
import dev.dryaides.minuit.theme.Skin;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.widget.CutTips;
import dev.dryaides.minuit.widget.Ink;
import dev.dryaides.minuit.widget.OverlayLayer;
import dev.dryaides.minuit.widget.PixelArt;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.TextLayout;
import dev.dryaides.minuit.widget.TextStyle;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.internal.ImageSource;
import dev.dryaides.minuit.internal.DrawStats;
import dev.dryaides.minuit.internal.GuiPart;
import dev.dryaides.minuit.internal.Inspector;
import dev.dryaides.minuit.internal.LayoutFindings;
import dev.dryaides.minuit.internal.Masks;
import dev.dryaides.minuit.internal.Redraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Every drawing call of the kit. {@code client.GuiDraw} is the one implementation that names
 * Minecraft's renderer, so a Minecraft version change touches that class only, and a bench draws
 * the same widgets into an image through its own implementation.
 *
 * <p>Text is a plain string, already translated: that is what lets this class and every widget
 * built on it load without the game.
 */
public abstract class Draw {

    /** The width a {@link #tooltip} wraps its lines at, as the game's item tooltips. */
    protected static final int TOOLTIP_WIDTH = 190;

    public static final String ELLIPSIS = "...";

    private Theme theme;

    /**
     * The theme of the component being drawn, for art that has no theme of its own ({@link FramedIcon}); the
     * default theme outside a component's draw.
     */
    public Theme theme() {
        return this.theme != null ? this.theme : Themes.defaultTheme();
    }

    public Theme useTheme(Theme theme) {
        Theme before = this.theme;
        this.theme = theme;
        return before;
    }

    private boolean onFace;

    public boolean onFace() {
        return this.onFace;
    }

    public boolean onFace(boolean onFace) {
        boolean before = this.onFace;
        this.onFace = onFace;
        return before;
    }

    public float partHover;
    public boolean partActive = true;
    public Skin cascadeSkin;

    private static final java.util.Map<String, String> CUTS = new java.util.LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, String> eldest) {
            return size() > 512;
        }
    };

    public CutTips cuts;
    public int cutsMuted;
    public boolean cutsOff;
    public BaseComponent cutComponent;
    public boolean cutHovered;

    protected abstract void rect(int x0, int y0, int x1, int y1, int argb);

    protected abstract void string(String text, int x, int y, int argb);

    public abstract int width(String text);

    /**
     * The icon of item {@code itemId} ({@code namespace:path}), 16 by 16 at {@code x, y}. Drawn by the
     * game's host; a bench without items draws nothing.
     */
    public void item(String itemId, int x, int y) {
    }

    /**
     * An item icon, 16 by 16 at {@code x, y}: the game draws the stack or the id; a renderer without the
     * item's texture leaves the slot empty rather than invent one.
     */
    public void item(ItemView item, int x, int y) {
    }

    /** What the game draws over an item: here the count when above one, white with the game's shadow. */
    public void itemDecorations(ItemView item, int x, int y) {
        itemDecorations(item, x, y, item.count() <= 1 ? null : Integer.toString(item.count()));
    }

    /**
     * The decorations with {@code count} drawn in place of the stack's own count, or no count for null:
     * a storage slot's {@code 1.2k}. The game keeps the damage bar and cooldown.
     */
    public void itemDecorations(ItemView item, int x, int y, String count) {
        if (count == null || count.isEmpty()) {
            return;
        }
        int left = x + 17 - width(count);
        int shadow = faded(0xFF3F3F3F);
        if (!readable(shadow)) {
            return;
        }
        string(count, left + 1, y + 10, shadow);
        string(count, left, y + 9, faded(0xFFFFFFFF));
    }

    /**
     * The game's own tooltip for the item at the mouse, queued for the end of the frame.
     *
     * @return false when this renderer has none; the caller then shows the item's name
     */
    public boolean itemTooltip(ItemView item, int mx, int my) {
        return false;
    }

    /**
     * Hands {@code tip} to the game's own tooltip pipeline for this frame, in {@code theme} (null: the game's box),
     * kept inside {@code area}.
     *
     * @return false when this renderer has no such pipeline; the caller then lays the tip out itself
     */
    @Incubating
    public boolean tip(Tip tip, int mx, int my, Theme theme, Box area) {
        return false;
    }

    /**
     * The game's item tooltip (name, enchantments, lore and the rest the game lists) as lines of runs, colours kept,
     * for a {@link Tip.Item} part minuit lays out itself. Null when this renderer has none or every line is blank;
     * the caller then shows the item's name. Renderers build the lines with {@code internal.ItemTipLines}.
     */
    @Incubating
    public List<List<Span>> itemTip(ItemView item) {
        return null;
    }

    /**
     * A sprite of the game's atlas {@code atlas} ({@link SpriteIcon}) stretched to {@code w} by {@code h}.
     * The base reads the sprite's own file, {@code namespace:textures/path.png}.
     *
     * @param alpha 0 to 1
     */
    public void sprite(String atlas, String sprite, int x, int y, int w, int h, float alpha) {
        image(SpriteIcon.file(atlas, sprite), x, y, w, h, w, h, alpha);
    }

    /**
     * An entity turned by {@code yaw} and {@code pitch} (degrees) in the box from {@code x0, y0} to
     * {@code x1, y1}.
     *
     * The base draws the game's box model from the texture {@link #texels} reads ({@link EntitySketch}); the game
     * overrides this with its own renderer.
     *
     * @return false when this renderer draws no such entity; the caller then draws its stand-in
     */
    public boolean entity(EntityView view, int x0, int y0, int x1, int y1, float yaw, float pitch) {
        return EntitySketch.draw(this, view, x0, y0, x1, y1, yaw, pitch);
    }

    /**
     * The pixels of texture {@code namespace:path.png}, for what the base draws from texels: an entity's box model.
     *
     * @return null when this renderer cannot read it, or not yet
     */
    public ImageSource.Pixels texels(String texture) {
        return null;
    }

    /**
     * One run of formatted text in {@code style} ({@link RichText#BOLD} and the rest). The base draws what
     * the game's font does: bold twice, 1 px apart; underline and strikethrough as lines; obfuscated as
     * random glyphs of the same width; italic upright, since the shear needs the font.
     */
    protected void styledString(String text, int x, int y, int argb, int style) {
        String shown = (style & RichText.OBFUSCATED) != 0 ? obfuscate(text) : text;
        boolean bold = (style & RichText.BOLD) != 0;
        if (!bold) {
            string(shown, x, y, argb);
        } else {
            int pen = x;
            for (int i = 0; i < shown.length(); ) {
                int cp = shown.codePointAt(i);
                String glyph = new String(Character.toChars(cp));
                string(glyph, pen, y, argb);
                string(glyph, pen + 1, y, argb);
                pen += width(glyph) + 1;
                i += Character.charCount(cp);
            }
        }
        int w = styledWidth(text, style);
        if ((style & RichText.UNDERLINE) != 0) {
            rect(x, y + 9, x + w, y + 10, argb);
        }
        if ((style & RichText.STRIKE) != 0) {
            rect(x, y + 4, x + w, y + 5, argb);
        }
    }

    public final void styled(String text, int x, int y, int color, int style) {
        if (style == 0) {
            text(text, x, y, color);
        } else {
            int argb = faded(textColor(color));
            if (readable(argb)) {
                styledString(text, x, y, argb, style);
            }
        }
    }

    /** The width of {@code text} drawn in {@code style}: one more pixel per glyph when bold. */
    public int styledWidth(String text, int style) {
        int w = width(text);
        return (style & RichText.BOLD) != 0 ? w + text.codePointCount(0, text.length()) : w;
    }

    private String obfuscate(String text) {
        StringBuilder out = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            String glyph = new String(Character.toChars(cp));
            int target = width(glyph);
            String pick = glyph;
            if (cp != ' ') {
                for (int tries = 0; tries < 16; tries++) {
                    String candidate = String.valueOf((char) ('!' + random.nextInt(94)));
                    if (width(candidate) == target) {
                        pick = candidate;
                        break;
                    }
                }
            }
            out.append(pick);
        }
        return out.toString();
    }

    /**
     * Formatted text on one line from {@code x, y}; a run with colour 0 takes {@code defaultColor}, and a
     * link takes the accent the caller passes as {@code linkColor}.
     */
    public final void rich(RichText text, int x, int y, int defaultColor) {
        rich(text, x, y, defaultColor, defaultColor);
    }

    /** Same, links in {@code linkColor} and underlined. */
    public final void rich(RichText text, int x, int y, int defaultColor, int linkColor) {
        rich(text, x, y, defaultColor, linkColor, 0);
    }

    /**
     * Same, on an opaque {@code under} (0 for unknown): a formatting colour (the {@code §} codes) that
     * falls under 4.5:1 there is nudged toward black or white until it reads, keeping its hue; the default
     * and link colours are the caller's and stay as given.
     */
    public final void rich(RichText text, int x, int y, int defaultColor, int linkColor, int under) {
        rich(text, x, y, defaultColor, linkColor, under, null, linkColor);
    }

    public final void rich(RichText text, int x, int y, int defaultColor, int linkColor, int under, String hot, int hotColor) {
        int pen = x;
        for (RichText.Run run : text.runs()) {
            richRun(run, pen, y, defaultColor, linkColor, under, hot, hotColor, 0);
            pen += styledWidth(run.text(), run.style());
        }
    }

    private void richRun(RichText.Run run, int x, int y, int defaultColor, int linkColor, int under, String hot,
                         int hotColor, int stretch) {
        int color = run.link() != null ? (run.link().equals(hot) ? hotColor : linkColor) : run.color() == 0 ? defaultColor
                : under == 0 ? run.color() : Ink.readable(run.color(), under, Ink.TEXT);
        int style = run.link() != null ? run.style() | RichText.UNDERLINE : run.style();
        int argb = faded(textColor(color));
        if (readable(argb)) {
            styledString(run.text(), x, y, argb, style);
            if (stretch > 0) {
                int x0 = x + styledWidth(run.text(), run.style());
                if ((style & RichText.UNDERLINE) != 0) {
                    rect(x0, y + 9, x0 + stretch, y + 10, argb);
                }
                if ((style & RichText.STRIKE) != 0) {
                    rect(x0, y + 4, x0 + stretch, y + 5, argb);
                }
            }
        }
    }

    /**
     * A {@link TextLayout} from {@code x, y}, each run as {@link #rich} draws it: colour 0 in {@code defaultColor},
     * links in {@code linkColor} and underlined, the underline carried across a gap justify widened inside a link.
     */
    @Incubating
    public final void laid(TextLayout layout, int x, int y, int defaultColor, int linkColor) {
        laid(layout, x, y, defaultColor, linkColor, 0);
    }

    /** Same, on an opaque {@code under} (0 for unknown), as {@link #rich(RichText, int, int, int, int, int)}. */
    @Incubating
    public final void laid(TextLayout layout, int x, int y, int defaultColor, int linkColor, int under) {
        for (TextLayout.Line line : layout.lines()) {
            laidLine(line, x, y, defaultColor, linkColor, under, null, linkColor);
        }
    }

    public final void laidLine(TextLayout.Line line, int x, int y, int defaultColor, int linkColor, int under, String hot,
                        int hotColor) {
        List<TextLayout.Placed> runs = line.runs();
        for (int i = 0; i < runs.size(); i++) {
            TextLayout.Placed p = runs.get(i);
            RichText.Run run = p.run();
            int stretch = 0;
            if (i + 1 < runs.size() && run.text().isBlank() && (run.link() != null || (run.style() & RichText.UNDERLINE) != 0)) {
                RichText.Run next = runs.get(i + 1).run();
                if (Objects.equals(next.link(), run.link()) && (run.link() != null || (next.style() & RichText.UNDERLINE) != 0)) {
                    stretch = runs.get(i + 1).x() - p.x() - styledWidth(run.text(), run.style());
                }
            }
            richRun(run, x + p.x(), y + line.y(), defaultColor, linkColor, under, hot, hotColor, stretch);
        }
        laidCut(line, x, y);
    }

    /** The longest prefix of {@code text} that is at most {@code maxWidth} pixels wide, no ellipsis. */
    public abstract String cut(String text, int maxWidth);

    /**
     * Part of a texture, {@code texture} written {@code namespace:path/to/file.png}.
     *
     * @param alpha 0 to 1
     */
    public abstract void blit(String texture, int x, int y, int u, int v, int w, int h, int texW, int texH,
                              float alpha);

    /**
     * Whether the game or a resource pack has {@code texture}, written as for {@link #blit}. True where the
     * port cannot tell; a port answers from a cache, so asking every frame costs nothing.
     */
    @Incubating
    public boolean hasTexture(String texture) {
        return true;
    }

    /**
     * A whole texture of {@code texW} by {@code texH} stretched to {@code w} by {@code h}: a thumbnail.
     * The default goes through {@link #blitRegion}, so the whole source reaches the box, never a crop of it.
     */
    public void image(String texture, int x, int y, int w, int h, int texW, int texH, float alpha) {
        blitRegion(texture, x, y, w, h, 0, 0, texW, texH, texW, texH, alpha);
    }

    /**
     * {@link #image} multiplied by {@code argb}: the rgb multiplies each texel, the alpha its opacity. A white
     * {@code argb} goes through {@link #image}, so a renderer's own image path (map marker files) still applies.
     */
    @Incubating
    public void imageTinted(String texture, int x, int y, int w, int h, int texW, int texH, int argb) {
        if ((argb & 0xFFFFFF) == 0xFFFFFF) {
            image(texture, x, y, w, h, texW, texH, (argb >>> 24) / 255F);
        } else {
            blitTinted(texture, x, y, w, h, 0, 0, texW, texH, texW, texH, argb);
        }
    }

    /**
     * The {@code regionW} by {@code regionH} part of a texture at ({@code u}, {@code v}) drawn into a
     * {@code w} by {@code h} box: a face of a skin, a cropped thumbnail. The default scales the 1:1
     * blit by the width ratio; a renderer that can stretch overrides this.
     */
    public void blitRegion(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, float alpha) {
        push(x, y, w / (float) Math.max(1, regionW));
        blit(texture, 0, 0, u, v, regionW, regionH, texW, texH, alpha);
        pop();
    }

    /**
     * The {@code regionW} by {@code regionH} part of a texture at ({@code u}, {@code v}) stretched into a
     * {@code w} by {@code h} box, multiplied by {@code argb}: the rgb multiplies each texel, the alpha its opacity.
     * {@code 0xFFFFFFFF} draws it as is. The default keeps the alpha and drops the colour; a renderer that tints
     * overrides it and {@link #tints()} says so.
     */
    @Incubating
    public void blitTinted(String texture, int x, int y, int w, int h, int u, int v, int regionW, int regionH,
                           int texW, int texH, int argb) {
        blitRegion(texture, x, y, w, h, u, v, regionW, regionH, texW, texH, (argb >>> 24) / 255F);
    }

    /**
     * {@code count} {@link #blitTinted} calls of one texture and colour that do not overlap, {@code boxes} holding
     * x, y, w, h, u, v, regionW, regionH for each: the tiles of a repeated texture. The default draws them one by one;
     * a renderer that places each draw over what it covers (26.x) sends them as one group, so a panel of hundreds
     * of tiles costs one placement.
     */
    @Incubating
    public void blitTintedTiles(String texture, int[] boxes, int count, int texW, int texH, int argb) {
        for (int i = 0, at = 0; i < count; i++, at += 8) {
            blitTinted(texture, boxes[at], boxes[at + 1], boxes[at + 2], boxes[at + 3], boxes[at + 4], boxes[at + 5],
                    boxes[at + 6], boxes[at + 7], texW, texH, argb);
        }
    }

    /**
     * A sprite of the game's atlas {@code atlas} stretched to {@code w} by {@code h}, multiplied by {@code argb}.
     * The default draws {@link #sprite} with the alpha of {@code argb}.
     */
    @Incubating
    public void spriteTinted(String atlas, String sprite, int x, int y, int w, int h, int argb) {
        sprite(atlas, sprite, x, y, w, h, (argb >>> 24) / 255F);
    }

    /** True when {@link #blitTinted} and {@link #spriteTinted} honour the colour. False in the base. */
    @Incubating
    public boolean tints() {
        return false;
    }

    /**
     * A copy of {@code texture} whose texels are white and keep their alpha, for a silhouette tinted by
     * {@link #blitTinted}; null when this renderer cannot make one (not {@link #tints()}, or the pixels are not
     * readable yet). The base bakes it once per texture through the installed {@link ImageSource} and forgets it
     * on a resource reload.
     */
    @Incubating
    protected String maskOf(String texture) {
        return tints() ? Masks.of(texture) : null;
    }

    /** Screen pixels per GUI pixel, for {@link #crispScale}; 0 when this renderer does not know it. */
    public int guiScale() {
        return 0;
    }

    /**
     * Screen pixels per pixel drawn now: {@link #guiScale()} times the scale of the open {@link #push}es,
     * rounded; 0 when the renderer does not know its GUI scale. Feed {@link #crispScale} and {@link #snap} with
     * this, not with {@code guiScale()}, so text inside a scaled frame snaps to whole screen pixels.
     */
    @Incubating
    public final int pixelScale() {
        int gs = guiScale();
        return gs <= 0 ? 0 : Math.max(1, Math.round(gs * this.atScale));
    }

    /**
     * The game's own art for {@code part} stretched to {@code w} by {@code h}, so a resource pack restyles it.
     *
     * @param alpha 0 to 1
     * @return false when this renderer has no game art: the caller draws its pixel copy
     */
    public boolean guiPart(GuiPart part, int x, int y, int w, int h, float alpha) {
        return false;
    }

    /**
     * Starts a new layer over everything drawn so far, so what comes next covers the game's items
     * drawn in between. No-op where draws already land in call order.
     */
    public void nextLayer() {
    }

    private float alpha = 1F;

    /** The opacity under which items are not drawn: an opaque item would outlive what fades round it. */
    public static final float ITEM_ALPHA_FLOOR = 0.5F;
    private float[] alphas = new float[8];
    private int alphaDepth;

    /**
     * Multiplies the opacity of every fill, gradient, text, texture and sprite drawn after it by {@code alpha}
     * (0 to 1), until {@link #popAlpha}; nested calls multiply. The game renders item and entity models without a
     * colour to fade: entities draw opaque, items opaque from {@link #ITEM_ALPHA_FLOOR} up and not at all under it.
     * Text whose faded alpha falls under 4 of 255 is not drawn.
     */
    @Incubating
    public final void pushAlpha(float alpha) {
        if (this.alphaDepth == this.alphas.length) {
            this.alphas = java.util.Arrays.copyOf(this.alphas, this.alphas.length * 2);
        }
        this.alphas[this.alphaDepth++] = this.alpha;
        this.alpha *= Math.max(0F, Math.min(1F, alpha));
    }

    public final void pushAlphaAt(float alpha) {
        pushAlpha(1F);
        this.alpha = Math.max(0F, Math.min(1F, alpha));
    }

    @Incubating
    public final void popAlpha() {
        if (this.alphaDepth > 0) {
            this.alpha = this.alphas[--this.alphaDepth];
        }
    }

    /** The product of the open {@link #pushAlpha} calls; 1 with none open. */
    @Incubating
    public final float alpha() {
        return this.alpha;
    }

    /**
     * {@code argb} with its alpha multiplied by {@link #alpha()}. Draw applies it to fills, gradients and text; a
     * renderer applies it where it sends a texture or sprite colour to the game, once per draw.
     */
    @Incubating
    public final int faded(int argb) {
        if (this.alpha >= 1F) {
            return argb;
        }
        int a = Math.round((argb >>> 24) * this.alpha);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** False while the opacity is under {@link #ITEM_ALPHA_FLOOR}: a renderer then skips items and their decorations. */
    protected final boolean itemShown() {
        return this.alpha >= ITEM_ALPHA_FLOOR;
    }

    /** An opacity of 0 to 1 multiplied by {@link #alpha()}. */
    @Incubating
    protected final float faded(float alpha) {
        return alpha * this.alpha;
    }

    private float atX;
    private float atY;
    private float atScale = 1F;
    private float[] saved = new float[24];
    private int depth;
    private OverlayLayer layer;

    /**
     * Moves by ({@code x}, {@code y}) and scales by {@code scale} what follows, until {@link #pop}. The kit keeps
     * the sum of the open pushes, so a popup queued in {@link #overlay} is drawn later at the same place.
     */
    public final void push(float x, float y, float scale) {
        if (this.depth * 3 + 3 > this.saved.length) {
            this.saved = java.util.Arrays.copyOf(this.saved, this.saved.length * 2);
        }
        int at = this.depth++ * 3;
        this.saved[at] = this.atX;
        this.saved[at + 1] = this.atY;
        this.saved[at + 2] = this.atScale;
        this.atX += this.atScale * x;
        this.atY += this.atScale * y;
        this.atScale *= scale;
        pushPose(x, y, scale);
    }

    public final void pop() {
        if (this.depth > 0) {
            int at = --this.depth * 3;
            this.atX = this.saved[at];
            this.atY = this.saved[at + 1];
            this.atScale = this.saved[at + 2];
        }
        popPose();
    }

    /** The renderer's own push: translate by ({@code x}, {@code y}), then scale. */
    protected abstract void pushPose(float x, float y, float scale);

    protected abstract void popPose();

    public final float atX() {
        return this.atX;
    }

    public final float atY() {
        return this.atY;
    }

    public final float atScale() {
        return this.atScale;
    }

    /**
     * Where {@code x}, given here under the open pushes, lands on the game's screen: the place a game tooltip,
     * drawn at the game's own size, is handed.
     */
    protected final int screenX(int x) {
        return Math.round(this.atX + this.atScale * x);
    }

    protected final int screenY(int y) {
        return Math.round(this.atY + this.atScale * y);
    }

    /**
     * Runs {@code draw} with the open pushes undone, for a game tooltip drawn at once: it then takes
     * {@link #screenX}/{@link #screenY} places and keeps to the game's screen edges at the game's size.
     */
    protected final void unscaled(Runnable draw) {
        this.cutsMuted++;
        try {
            if (this.atX == 0F && this.atY == 0F && this.atScale == 1F) {
                draw.run();
                return;
            }
            pushPose(-this.atX / this.atScale, -this.atY / this.atScale, 1F / this.atScale);
            try {
                draw.run();
            } finally {
                popPose();
            }
        } finally {
            this.cutsMuted--;
        }
    }

    public final OverlayLayer layer() {
        return this.layer;
    }

    public final void layer(OverlayLayer layer) {
        this.layer = layer;
    }

    /**
     * A popup for the {@link OverlayLayer}: queued with the current transform and drawn by the root host on top of
     * the screen, outside every scissor, and given the input first while it is open. With no host drawing (a widget
     * drawn alone) it is painted here at once. {@code target} answers the input in the coordinates of this call.
     */
    public final OverlayLayer.Entry overlay(BaseComponent target, int mx, int my, OverlayLayer.Painter painter) {
        if (this.layer != null) {
            return this.layer.add(this, target, painter);
        }
        OverlayLayer.Entry e = new OverlayLayer.Entry(target, painter, 0F, 0F, 1F);
        OverlayLayer.paint(this, e, mx, my);
        return e;
    }

    /**
     * Clips what follows to the box from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}), given in the
     * same coordinates as a fill drawn here: under a {@link #push} it moves and scales with it. Each box
     * is cut to the one open under it; {@link #endScissor} closes the last one.
     */
    public abstract void scissor(int x0, int y0, int x1, int y1);

    public abstract void endScissor();

    private float[] childClips = new float[16];
    private BaseComponent[] childClipOwners = new BaseComponent[4];
    private int childClipDepth;

    /**
     * Incubating. A {@link #scissor} round the child widgets a container draws next, closed by
     * {@link #endClipChildren}. A child whose box lies inside it on a side may draw its effects' bleed past that side
     * (a lift, an outline, a glow), since nothing of the container's own is cut there.
     */
    @Incubating
    public final void clipChildren(int x0, int y0, int x1, int y1) {
        scissor(x0, y0, x1, y1);
        if (this.childClipDepth == this.childClipOwners.length) {
            this.childClipOwners = java.util.Arrays.copyOf(this.childClipOwners, this.childClipDepth * 2);
            this.childClips = java.util.Arrays.copyOf(this.childClips, this.childClipDepth * 8);
        }
        int at = this.childClipDepth * 4;
        this.childClips[at] = this.atX + this.atScale * x0;
        this.childClips[at + 1] = this.atY + this.atScale * y0;
        this.childClips[at + 2] = this.atX + this.atScale * x1;
        this.childClips[at + 3] = this.atY + this.atScale * y1;
        this.childClipOwners[this.childClipDepth++] = this.cutComponent;
    }

    @Incubating
    public final void endClipChildren() {
        if (this.childClipDepth > 0) {
            this.childClipOwners[--this.childClipDepth] = null;
        }
        endScissor();
    }

    public final boolean clipsChildrenOf(BaseComponent owner) {
        return this.childClipDepth > 0 && owner != null && this.childClipOwners[this.childClipDepth - 1] == owner;
    }

    public final int childClip(int side) {
        float v = this.childClips[(this.childClipDepth - 1) * 4 + side];
        return Math.round((v - ((side & 1) == 0 ? this.atX : this.atY)) / this.atScale);
    }

    /** Queued and drawn by the game at the end of the frame, above everything else. */
    public abstract void tooltip(List<String> lines, int x, int y);

    public final void fill(int x0, int y0, int x1, int y1, int argb) {
        if (x1 > x0 && y1 > y0) {
            if (DrawStats.ENABLED && DrawStats.target == this) {
                DrawStats.fills++;
            }
            if (Inspector.inks != null && Inspector.target == this) {
                Inspector.inks.add(argb);
            }
            rect(x0, y0, x1, y1, faded(argb));
        }
    }

    /**
     * {@link #fill} on each of {@code count} boxes that do not overlap, {@code rects} holding x0, y0, x1, y1, argb per
     * box: the runs of one pixel-art picture. Same pixels as one fill each; a renderer that places each draw over what
     * it covers (26.x) sends them as one group. Rewrites {@code rects} in place.
     */
    @Incubating
    public final void fills(int[] rects, int count) {
        int kept = 0;
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            int argb = rects[at + 4];
            if (rects[at + 2] > rects[at] && rects[at + 3] > rects[at + 1]) {
                if (DrawStats.ENABLED && DrawStats.target == this) {
                    DrawStats.fills++;
                }
                if (Inspector.inks != null && Inspector.target == this) {
                    Inspector.inks.add(argb);
                }
                int to = kept * 5;
                rects[to] = rects[at];
                rects[to + 1] = rects[at + 1];
                rects[to + 2] = rects[at + 2];
                rects[to + 3] = rects[at + 3];
                rects[to + 4] = faded(argb);
                kept++;
            }
        }
        if (kept > 0) {
            rects(rects, kept);
        }
    }

    /** The boxes of {@link #fills}, colours already faded. The default sends each to {@link #rect}. */
    @Incubating
    protected void rects(int[] rects, int count) {
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            rect(rects[at], rects[at + 1], rects[at + 2], rects[at + 3], rects[at + 4]);
        }
    }

    /**
     * An arc or a whole ring of whole GUI pixels, centred on the corner between four pixels at {@code (cx, cy)}, its
     * outer edge {@code radius} pixels out and {@code thickness} pixels wide. Degrees run clockwise from 12 o'clock;
     * a sweep of 360 or more is the whole ring and a negative one runs anticlockwise. The raster is {@link PixelArt}'s
     * ring, the same under both mirrors, kept per radius and thickness, so a moving sweep costs one pass over the
     * rows and allocates nothing. Drawn with {@link #fills}, so every renderer shows the same pixels.
     */
    @Incubating
    public final void ring(int cx, int cy, int radius, int thickness, double startDeg, double sweepDeg, int argb) {
        RingArt.draw(this, cx, cy, radius, thickness, startDeg, sweepDeg, 0, 0, argb);
    }

    /**
     * {@link #ring} cut in dashes {@code on} pixels long with {@code off} pixels between, counted along the ring's
     * middle from the counter-clockwise end of the arc: {@code startDeg} for a positive sweep,
     * {@code startDeg + sweepDeg} for a negative one.
     */
    @Incubating
    public final void ringDashed(int cx, int cy, int radius, int thickness, double startDeg, double sweepDeg, int on,
            int off, int argb) {
        RingArt.draw(this, cx, cy, radius, thickness, startDeg, sweepDeg, on, off, argb);
    }

    /**
     * A straight line of whole GUI pixels from one pixel to the other, both ends included, {@code width} pixels
     * thick and centred on the path. Runs of pixels on one row (or one column, for a steep line) go out as one
     * fill, so a long flat line costs a few fills, not one per pixel.
     */
    @Incubating
    public void line(int x0, int y0, int x1, int y1, int width, int argb) {
        stroke(x0, y0, x1, y1, width, 0, 0, 0F, argb);
    }

    /**
     * A straight stroke between two points in GUI units, {@code width} thick and centred on the path, its ends
     * square. A renderer that can rotate a rectangle draws it at screen resolution ({@link #drawsSegments}); the
     * default is {@link #line} between the nearest pixels, so every renderer draws something.
     */
    @Incubating
    public final void segment(float x0, float y0, float x1, float y1, float width, int argb) {
        if (width <= 0F || !drawsSegments() || !rotatedRect(x0, y0, x1, y1, width, faded(argb))) {
            line(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1), Math.max(1, Math.round(width)), argb);
            return;
        }
        if (DrawStats.ENABLED && DrawStats.target == this) {
            DrawStats.fills++;
        }
    }

    /**
     * {@link #segment} on each of {@code count} strokes, {@code coords} holding x0, y0, x1, y1, width per stroke and
     * {@code inks} its colour, drawn in order: the legs of many links. Same pixels as one segment each; a renderer
     * that places each draw over what it covers (26.x) sends them as one group.
     */
    @Incubating
    public final void segments(float[] coords, int[] inks, int count) {
        if (count > 1 && drawsSegments()) {
            if (fadedInks.length < count) {
                fadedInks = new int[Math.max(count, fadedInks.length * 2)];
            }
            for (int i = 0; i < count; i++) {
                fadedInks[i] = faded(inks[i]);
            }
            if (turnedRects(coords, fadedInks, count)) {
                if (DrawStats.ENABLED && DrawStats.target == this) {
                    DrawStats.fills += count;
                }
                return;
            }
        }
        for (int i = 0, at = 0; i < count; i++, at += 5) {
            segment(coords[at], coords[at + 1], coords[at + 2], coords[at + 3], coords[at + 4], inks[i]);
        }
    }

    private int[] fadedInks = new int[0];

    /**
     * The strokes of {@link #segments} as one group, colours already faded. Returns false, drawing nothing, when the
     * renderer has no group send; the caller then draws each one.
     */
    @Incubating
    protected boolean turnedRects(float[] coords, int[] inks, int count) {
        return false;
    }

    /** True when {@link #segment} draws a rotated rectangle at screen resolution, false when it falls back to pixels. */
    @Incubating
    public boolean drawsSegments() {
        return false;
    }

    /**
     * The rectangle of {@link #segment}, colour already faded: from (x0, y0) to (x1, y1) in the current pose,
     * {@code width} across. Returns false when it drew nothing, so the caller falls back to pixels.
     */
    @Incubating
    protected boolean rotatedRect(float x0, float y0, float x1, float y1, float width, int argb) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-3F) {
            return false;
        }
        float half = width / 2F / len;
        if (!pushTurned(x0 + dy * half, y0 - dx * half, (float) Math.atan2(dy, dx), len, width)) {
            return false;
        }
        rect(0, 0, 1, 1, argb);
        popPose();
        return true;
    }

    /**
     * Pushes a pose moved to (x, y), turned by {@code radians} and stretched by (sx, sy), so the unit square
     * lands as a turned rectangle; {@link #popPose} undoes it. Returns false, pushing nothing, where the
     * renderer cannot turn its pose.
     */
    protected boolean pushTurned(float x, float y, float radians, float sx, float sy) {
        return false;
    }

    /** {@link #pushTurned} for minuit's own packages; pair it with {@link #popTurned}. */
    @Internal
    public final boolean pushTurnedPose(float x, float y, float radians, float sx, float sy) {
        return pushTurned(x, y, radians, sx, sy);
    }

    /** Undoes {@link #pushTurnedPose}. */
    @Internal
    public final void popTurned() {
        popPose();
    }

    /**
     * A dashed {@link #line}: {@code on} pixels drawn, {@code off} pixels skipped, measured along the line.
     * The pattern starts {@code phase} pixels in, so legs of a path can carry the dashes on from one to the next.
     */
    @Incubating
    public void dashedLine(int x0, int y0, int x1, int y1, int width, int on, int off, float phase, int argb) {
        stroke(x0, y0, x1, y1, width, Math.max(1, on), Math.max(0, off), phase, argb);
    }

    /**
     * Connected {@link #line}s through the first {@code count} points of {@code xs} and {@code ys};
     * {@code closed} also joins the last point back to the first.
     */
    @Incubating
    public void polyline(int[] xs, int[] ys, int count, boolean closed, int width, int argb) {
        int n = Math.min(count, Math.min(xs.length, ys.length));
        for (int i = 0; i + 1 < n; i++) {
            line(xs[i], ys[i], xs[i + 1], ys[i + 1], width, argb);
        }
        if (closed && n > 2) {
            line(xs[n - 1], ys[n - 1], xs[0], ys[0], width, argb);
        }
    }

    private void stroke(int x0, int y0, int x1, int y1, int width, int dashOn, int dashOff, float phase, int color) {
        if (width <= 0) {
            return;
        }
        boolean dashed = dashOn > 0 && dashOff > 0;
        int period = dashOn + dashOff;
        if (!Float.isFinite(phase)) {
            phase = 0F;
        } else if (phase < 0F && dashed) {
            phase = phase % period + period;
        }
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        boolean xMajor = dx >= dy;
        int steps = Math.max(dx, dy);
        float per = steps == 0 ? 0F : (float) Math.hypot(dx, dy) / steps;
        int off = width / 2;
        int err = dx - dy;
        int x = x0;
        int y = y0;
        boolean open = false;
        int rx0 = 0;
        int ry0 = 0;
        int rx1 = 0;
        int ry1 = 0;
        for (int i = 0; i <= steps; i++) {
            boolean on = !dashed || (phase + i * per) % period < dashOn;
            if (open && (!on || (xMajor ? y != ry1 : x != rx1))) {
                fill(Math.min(rx0, rx1) - off, Math.min(ry0, ry1) - off,
                        Math.max(rx0, rx1) - off + width, Math.max(ry0, ry1) - off + width, color);
                open = false;
            }
            if (on) {
                if (!open) {
                    rx0 = x;
                    ry0 = y;
                    open = true;
                }
                rx1 = x;
                ry1 = y;
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                y += sy;
            }
        }
        if (open) {
            fill(Math.min(rx0, rx1) - off, Math.min(ry0, ry1) - off,
                    Math.max(rx0, rx1) - off + width, Math.max(ry0, ry1) - off + width, color);
        }
    }

    /**
     * A rectangle shaded between four corner colours, each channel blended linearly across and
     * down. A renderer with vertex colours sends it as one quad ({@link #shaded}) or one quad per
     * column ({@link #vertical}); the fallback is one fill per pixel, so keep it small.
     */
    public final void gradient(int x0, int y0, int x1, int y1, int topLeft, int topRight, int bottomLeft,
                               int bottomRight) {
        if (x1 > x0 && y1 > y0) {
            if (DrawStats.ENABLED && DrawStats.target == this) {
                DrawStats.gradients++;
            }
            shaded(x0, y0, x1, y1, faded(topLeft), faded(topRight), faded(bottomLeft), faded(bottomRight));
        }
    }

    /**
     * Four-corner gradient. A left-to-right one is a {@link #vertical} under a quarter turn where the renderer
     * turns its pose; any other splits into one {@link #vertical} band per column.
     */
    protected void shaded(int x0, int y0, int x1, int y1, int topLeft, int topRight, int bottomLeft,
                          int bottomRight) {
        if (topLeft == topRight && bottomLeft == bottomRight) {
            vertical(x0, y0, x1, y1, topLeft, bottomLeft);
            return;
        }
        if (topLeft == bottomLeft && topRight == bottomRight
                && pushTurned(x0, y1, (float) (-Math.PI / 2), 1F, 1F)) {
            vertical(0, 0, y1 - y0, x1 - x0, topLeft, topRight);
            popPose();
            return;
        }
        int w = x1 - x0;
        for (int col = 0; col < w; col++) {
            float u = w == 1 ? 0F : col / (float) (w - 1);
            vertical(x0 + col, y0, x0 + col + 1, y1, Shapes.mix(topLeft, topRight, u),
                    Shapes.mix(bottomLeft, bottomRight, u));
        }
    }

    /** Top-to-bottom gradient; the default sends one fill per pixel row. */
    protected void vertical(int x0, int y0, int x1, int y1, int top, int bottom) {
        int h = y1 - y0;
        if (DrawStats.ENABLED && DrawStats.target == this) {
            DrawStats.fills += h;
        }
        for (int row = 0; row < h; row++) {
            float v = h == 1 ? 0F : row / (float) (h - 1);
            rect(x0, y0 + row, x1, y0 + row + 1, Shapes.mix(top, bottom, v));
        }
    }

    private static int textColor(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    /**
     * Text with the game's drop shadow one pixel down and right, for HUD text over the world: the shadow is the
     * ink at a quarter brightness, as the game draws it, so white gets 0x3F3F3F.
     */
    @Incubating
    public final void shadowText(String text, int x, int y, int color) {
        int ink = textColor(color);
        text(text, x + 1, y + 1, (ink & 0xFF000000) | (ink & 0xFCFCFC) >> 2);
        text(text, x, y, ink);
    }

    public final void text(String text, int x, int y, int color) {
        if (DrawStats.ENABLED && DrawStats.target == this) {
            DrawStats.texts++;
        }
        if (Inspector.inks != null && Inspector.target == this) {
            Inspector.inks.add(color);
        }
        int argb = faded(textColor(color));
        if (readable(argb)) {
            if (this.cutsMuted == 0 && text.endsWith(ELLIPSIS) && scrolled(text, x, y, argb)) {
                return;
            }
            string(text, x, y, argb);
            if (this.cutsMuted == 0 && text.endsWith(ELLIPSIS)) {
                noteCut(text, x, y, width(text));
            }
        }
    }

    private boolean scrolled(String shown, int x, int y, int argb) {
        if (this.cuts == null || this.cutsOff) {
            return false;
        }
        String full = fullOf(shown);
        if (full == null) {
            return false;
        }
        int room = width(shown);
        if (!this.cutHovered && !this.cuts.pointerOver(this, x, y, room)) {
            return false;
        }
        MotionStyle style = this.cutComponent != null ? this.cutComponent.motion()
                : MotionStyle.resolve(BaseComponent.reducedMotion(), BaseComponent.playerMotion(), null,
                BaseComponent.screenMotion());
        if (style == MotionStyle.NONE) {
            return false;
        }
        float offset = CutScroll.offsetOf(full, width(full) - room, Redraw.quietClock());
        Redraw.ask();
        scissor(x, y, x + room, y + 9);
        push(-snap(offset, pixelScale()), 0F, 1F);
        string(full, x, y, argb);
        pop();
        endScissor();
        this.cuts.scrolled(full);
        if (LayoutFindings.enabled()) {
            this.cuts.note(this, x, y, room, shown, full);
        }
        return true;
    }

    private void noteCut(String shown, int x, int y, int w) {
        String full = fullOf(shown);
        if (full == null) {
            return;
        }
        if (this.cuts != null && !this.cutsOff) {
            this.cuts.add(this, x, y, w, shown, full);
        } else if (LayoutFindings.enabled()) {
            if (this.cuts != null) {
                this.cuts.note(this, x, y, w, shown, full);
            } else {
                CutTips.loose(this, x, y, w, shown, full);
            }
        }
    }

    public final void laidCut(TextLayout.Line line, int x, int y) {
        List<TextLayout.Placed> runs = line.runs();
        if (this.cutsMuted == 0 && !runs.isEmpty() && ELLIPSIS.equals(runs.get(runs.size() - 1).run().text())) {
            noteCut(line.plain(), x + line.left(), y + line.y(), line.width());
        }
    }

    public static void cutOf(String shown, String full) {
        if (!shown.isEmpty() && !shown.equals(full)) {
            synchronized (CUTS) {
                CUTS.put(shown, full);
            }
        }
    }

    static String fullOf(String cut) {
        synchronized (CUTS) {
            return CUTS.get(cut);
        }
    }

    /** The game's fonts draw a colour whose alpha is under 4 opaque, so such text is skipped. */
    private static boolean readable(int argb) {
        return (argb & 0xFC000000) != 0;
    }

    public final void centered(String text, int cx, int y, int color) {
        text(text, cx - width(text) / 2, y, color);
    }

    /**
     * The top of an icon set beside a line of text drawn at {@code textTop}: the icon's middle row on the
     * middle row of the font's 7-px capitals, so a 9 x 9 glyph overhangs the capitals by one pixel each way.
     */
    public static int iconTop(int textTop, int iconHeight) {
        return textTop + 3 - (iconHeight - 1) / 2;
    }

    public final void icon(IconArt icon, int x, int y, int color) {
        icon.draw(this, x, y, color, 1F);
    }

    /** Text cut with "..." so it never goes past {@code maxWidth} pixels. */
    public final void textFit(String text, int x, int y, int maxWidth, int color) {
        text(ellipsize(text, maxWidth), x, y, color);
    }

    /** Same, ending at {@code right} instead of starting at a left edge. */
    public final void textFitRight(String text, int right, int y, int maxWidth, int color) {
        String cut = ellipsize(text, maxWidth);
        text(cut, right - width(cut), y, color);
    }

    /** The text in {@code box}: one line, vertically centred, cut with "..." when too long. */
    public final void textIn(String text, Box box, int color) {
        textFit(text, box.x(), box.y() + (box.h() - 8) / 2 + (box.h() > 8 ? 1 : 0), box.w(), color);
    }

    /** The text cut to fit {@code maxWidth} pixels, with "..." when it was too long. */
    public final String ellipsize(String text, int maxWidth) {
        return ellipsize(text, maxWidth, text);
    }

    public final String ellipsize(String text, int maxWidth, String full) {
        String shown;
        if (width(text) <= maxWidth) {
            shown = text;
        } else if (width(ELLIPSIS) > maxWidth) {
            shown = "";
        } else {
            shown = cut(text, Math.max(0, maxWidth - width(ELLIPSIS))).stripTrailing() + ELLIPSIS;
        }
        if (!shown.isEmpty() && !shown.equals(full)) {
            synchronized (CUTS) {
                CUTS.put(shown, full);
            }
        }
        return shown;
    }

    /**
     * Text that shrinks before it is cut, so a long translation stays whole when it can.
     *
     * @param floor smallest scale allowed; below it the text is cut instead
     */
    public final void textShrink(String text, int x, int y, int maxWidth, int height, float floor,
                                 int color) {
        float scale = Math.min(1F, maxWidth / (float) Math.max(1, width(text)));
        String shown = text;
        if (scale < floor) {
            scale = floor;
            shown = ellipsize(text, (int) (maxWidth / scale));
        }
        if (scale >= 1F) {
            text(shown, x, y + (height - 8) / 2, color);
            return;
        }
        int gs = pixelScale();
        if (gs > 2) {
            scale = Math.max(Math.round(floor * gs) / (float) gs, (float) Math.floor(scale * gs) / gs);
            shown = ellipsize(text, (int) (maxWidth / scale));
        }
        push(snap(x, gs), snap(y + (height - 8 * scale) / 2F, gs), scale);
        text(shown, 0, 0, color);
        pop();
    }

    /**
     * The width {@link #textShrink} draws {@code text} at in {@code maxWidth}: at a GUI scale over 2 the scale is
     * rounded down to whole screen pixels, so a shrunk label is narrower than its room and a caller centres on this.
     */
    @Incubating
    public final int shrunkWidth(String text, int maxWidth, float floor) {
        float scale = Math.min(1F, maxWidth / (float) Math.max(1, width(text)));
        String shown = text;
        if (scale < floor) {
            scale = floor;
            shown = ellipsize(text, (int) (maxWidth / scale));
        }
        if (scale >= 1F) {
            return width(shown);
        }
        int gs = pixelScale();
        if (gs > 2) {
            scale = Math.max(Math.round(floor * gs) / (float) gs, (float) Math.floor(scale * gs) / gs);
            shown = ellipsize(text, (int) (maxWidth / scale));
        }
        return Math.min(maxWidth, (int) Math.ceil(width(shown) * scale));
    }

    /** Small text (three quarters) in {@code box}, cut when even that is too wide. */
    public final void small(String text, Box box, int color) {
        small(text, box, color, 0.75F, 0);
    }

    /**
     * {@code scale} rounded so that one font pixel covers a whole number of screen pixels: 0.75
     * gives 2/3 at GUI scale 3, 3/4 at 4, 4/5 at 5. At 1 and 2 no size between a half (unreadable)
     * and the full font is whole, so it stays as asked.
     */
    public static float crispScale(int guiScale, float scale) {
        if (guiScale <= 2) {
            return scale;
        }
        return Math.round(guiScale * scale) / (float) guiScale;
    }

    /** A position on a whole screen pixel, so scaled text does not straddle two; 0 leaves it as is. */
    public static float snap(float v, int guiScale) {
        return guiScale <= 0 ? v : Math.round(v * guiScale) / (float) guiScale;
    }

    /** Text at {@code scale} in {@code box}, vertically centred on a whole screen pixel, cut when too wide. */
    public final void small(String text, Box box, int color, float scale, int guiScale) {
        String shown = ellipsize(text, (int) (box.w() / scale));
        push(box.x(), snap(box.y() + (box.h() - 8 * scale) / 2F, guiScale), scale);
        text(shown, 0, 0, color);
        pop();
    }

    /** Text at {@code scale} ending at {@code right}, vertically centred in a row of {@code h}. */
    public final void smallRight(String text, int right, int y, int maxWidth, int h, int color, float scale,
                                 int guiScale) {
        String shown = ellipsize(text, (int) (maxWidth / scale));
        float width = width(shown) * scale;
        push(snap(right - width, guiScale), snap(y + (h - 8 * scale) / 2F, guiScale), scale);
        text(shown, 0, 0, color);
        pop();
    }

    /** Text at {@code scale} wrapped in {@code box}, at most {@code lines} lines of 8 pixels, the last one cut. */
    public final void smallWrapped(String text, Box box, int lines, int color, float scale) {
        push(box.x(), box.y(), scale);
        wrapped(text, 0, 0, (int) (box.w() / scale), lines, (int) (8 / scale), color);
        pop();
    }

    /**
     * Word wrap at {@code maxWidth} by {@link TextLayout}, like {@link #wrapAll}, except that a word longer than the
     * line is cut with "..." instead of broken.
     */
    public final List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text.isEmpty()) {
            return lines;
        }
        TextStyle style = TextStyle.DEFAULT.withBreakLongWords(false);
        for (TextLayout.Line line : TextLayout.lay(this, text, 0, Math.max(1, maxWidth), 9, style).lines()) {
            lines.add(line.plain());
        }
        return lines;
    }

    /**
     * Word wrap at {@code maxWidth} that loses nothing, by {@link TextLayout} with
     * {@link TextStyle#DEFAULT}: a word longer than the line is broken across lines instead of cut,
     * "
" starts a paragraph, and a paragraph's last line keeps at least two words.
     */
    public final List<String> wrapAll(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (maxWidth <= 0) {
            return lines;
        }
        for (TextLayout.Line line : TextLayout.lay(this, text, 0, maxWidth, 9, TextStyle.DEFAULT).lines()) {
            lines.add(line.plain());
        }
        if (lines.isEmpty()) {
            lines.add("");
        }
        return lines;
    }

    /**
     * Wrapped over at most {@code maxLines} lines of {@code lineHeight}, the last one ending in
     * "..." when the text did not fit.
     *
     * @return the number of lines drawn
     */
    public final int wrapped(String text, int x, int y, int maxWidth, int maxLines, int lineHeight, int color) {
        List<String> lines = wrap(text, maxWidth);
        int drawn = Math.min(lines.size(), maxLines);
        for (int i = 0; i < drawn; i++) {
            String line = lines.get(i);
            if (i == drawn - 1 && lines.size() > maxLines) {
                line = ellipsize(line + ELLIPSIS, maxWidth, text);
            }
            text(line, x, y + i * lineHeight, color);
        }
        return drawn;
    }
}
