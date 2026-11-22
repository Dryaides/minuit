package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.FullScreen;
import dev.dryaides.minuit.FullScreenPanel;
import dev.dryaides.minuit.ScreenBackground;
import dev.dryaides.minuit.SettingsPanel;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.ItemDropTarget;
import dev.dryaides.minuit.ItemSource;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.PanelComponent;
import dev.dryaides.minuit.ScreenAreas;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.TabsComponent;
import dev.dryaides.minuit.ThemeTab;
import dev.dryaides.minuit.internal.port.KeyStroke;
import dev.dryaides.minuit.internal.port.Platform;

import java.util.ArrayList;
import java.util.List;

/**
 * What {@code client.MinuitScreen} does with its panel: the glide in, the draw order, the mouse and
 * keys routed with the tab click and the capture rules. The screen converts each game event and
 * passes its panel; a false return lets the screen hand the event to the game. Not API.
 */
public final class ScreenLogic {

    private final HostCore host;
    /** The panel's glide in on its first frames, or null; its clock starts on the first frame drawn. */
    private Glide slide;
    private boolean slideDrawn;
    /** The mouse at the last frame, in the panel's coordinates. */
    private double mouseX = -1;
    private double mouseY = -1;
    /** The player's UI scale over the game's GUI scale, read at the screen's {@code init}; 1 draws at the game's. */
    private float scale = 1F;

    public ScreenLogic(HostCore host) {
        this.host = host;
    }

    /** The panel glides in from {@code from} on the next frames. */
    public void slideFrom(Slide from) {
        this.slide = new Glide(from, TabsComponent.SLIDE_MS);
        this.slide.replay();
        this.slideDrawn = false;
    }

    /**
     * Reads the player's UI scale for a screen of the game's {@code screenWidth} by {@code screenHeight} at
     * {@code gameGuiScale}; {@code follows} false keeps the game's scale. The panel is then built for
     * {@link #logical} sizes.
     */
    public void scale(boolean follows, int gameGuiScale, int screenWidth, int screenHeight) {
        this.scale = follows
                ? UiScale.factor(gameGuiScale, HostState.uiScaleSteps(), screenWidth, screenHeight)
                : 1F;
    }

    public float scale() {
        return this.scale;
    }

    /** A game GUI size in the panel's coordinates. */
    public int logical(int size) {
        return (int) (size / this.scale);
    }

    /**
     * {@link #draw(Draw, PanelComponent, int, int)} over {@code behind}, painted across the whole screen first. A
     * full-screen panel gets minuit's flat dim first, then the background its {@link FullScreen.Look} resolves to
     * (the player's {@code behind} unless the screen's look decides otherwise). A null {@code behind} draws neither.
     */
    public void draw(Draw d, PanelComponent current, int mouseX, int mouseY, ScreenBackground behind, int screenWidth,
                     int screenHeight) {
        this.subtitlesDue = this.subtitles != null && current != null && behind != null && current.fullScreen();
        if (current != null && behind != null) {
            // A drag with peekOnDrag lifts minuit's own dim and background with the panel, so the world shows.
            float kept = 1F - current.peekShown();
            if (current.fullScreen()) {
                FullScreen.Look own = look(current);
                FullScreen.Look.Resolved look = own.resolve();
                int dim = Math.round(255 * kept * look.dim() / 100F);
                if (dim > 0) {
                    d.fill(0, 0, screenWidth, screenHeight, dim << 24);
                }
                behind = own.backgroundOf(look.background());
            }
            if (!behind.id().equals(ScreenBackground.NONE) && kept > 0F) {
                d.pushAlpha(kept);
                behind.paint(d, current.theme().palette(), screenWidth, screenHeight);
                d.popAlpha();
            }
        }
        draw(d, current, mouseX, mouseY);
    }

    private Runnable subtitles;
    private boolean subtitlesDue;

    /**
     * The game's deferred subtitles, drawn over a full-screen panel's dim, background and face and under its popups
     * and tooltips; a port whose game defers them (26.x) passes its call and leaves it out of its own background.
     */
    public void subtitles(Runnable draw) {
        this.subtitles = draw;
    }

    /** The screen's own defaults: a full-screen panel's {@link FullScreen.Look}, {@link FullScreen.Look#NONE} for the rest. */
    static FullScreen.Look look(PanelComponent current) {
        if (current instanceof FullScreenPanel panel) {
            return panel.look();
        }
        if (current instanceof SettingsPanel panel && panel.fullScreen()) {
            return panel.look();
        }
        return FullScreen.Look.NONE;
    }

    /**
     * True when the game's own background (its dim, menu tile or gradient) must not be drawn under {@code current}:
     * minuit dims a full-screen panel itself.
     */
    public static boolean ownsBackdrop(PanelComponent current) {
        return current != null && current.fullScreen();
    }

    /** The game's in-world screen dim on 1.12.2 to 1.20.1 (Screen.renderBackground's gradient), top and bottom. */
    public static final int GAME_DIM_TOP = 0xC0101010;
    public static final int GAME_DIM_BOTTOM = 0xD0101010;

    /**
     * The game's background under a non-full-screen {@code current} on 1.12.2 to 1.20.1: the game's own call, except
     * during a peekOnDrag fade in a world, where its gradient is painted here at the kept opacity, since the game's
     * call cannot fade. Outside a world (the menu tile) the game's call stays: there is no world to show.
     */
    public static void gameBackdrop(Draw d, PanelComponent current, boolean inWorld, Runnable game, int screenWidth,
                                    int screenHeight) {
        float peek = current == null || !inWorld ? 0F : current.peekShown();
        if (peek <= 0F) {
            game.run();
            return;
        }
        if (peek < 1F) {
            d.pushAlpha(1F - peek);
            d.gradient(0, 0, screenWidth, screenHeight, GAME_DIM_TOP, GAME_DIM_TOP, GAME_DIM_BOTTOM, GAME_DIM_BOTTOM);
            d.popAlpha();
        }
    }

    /** The game's tiled menu background in a world on 1.20.5 and up (Screen.INWORLD_MENU_BACKGROUND, 32 by 32). */
    public static final String GAME_MENU_TILE = "minecraft:textures/gui/inworld_menu_background.png";
    private static final int GAME_MENU_TILE_SIZE = 32;

    /**
     * The game's blur and menu tile under a non-full-screen {@code current} on 1.20.5 and up: the game's own call,
     * except during a peekOnDrag fade in a world, where the game's tile is drawn here at the kept opacity and the blur
     * is left out, since neither the game's call nor its blur can fade. {@code afterGame} runs what the game's call
     * draws after the backdrop (the deferred subtitles on 26.x), so the peek keeps it.
     */
    public static void gameMenuBackdrop(Draw d, PanelComponent current, boolean inWorld, Runnable game,
                                        Runnable afterGame, int screenWidth, int screenHeight) {
        float peek = current == null || !inWorld ? 0F : current.peekShown();
        if (peek <= 0F) {
            game.run();
            return;
        }
        if (peek < 1F) {
            d.blit(GAME_MENU_TILE, 0, 0, 0, 0, screenWidth, screenHeight, GAME_MENU_TILE_SIZE, GAME_MENU_TILE_SIZE,
                    1F - peek);
        }
        afterGame.run();
    }

    /**
     * True when the game's blur stays under the full-screen {@code current}: its blur resolves on, its face is not
     * opaque and no peekOnDrag fade is under way (the game's blur cannot fade, so it goes as the drag starts).
     */
    public static boolean keepsBlur(PanelComponent current) {
        if (current != null && current.peekShown() > 0F) {
            return false;
        }
        FullScreen.Look.Resolved look = look(current).resolve();
        return look.blur() && (look.faceOpacity() < 100 || look.barsOnly());
    }

    public void draw(Draw d, PanelComponent current, int mouseX, int mouseY) {
        if (current == null) {
            return;
        }
        if (DrawStats.ENABLED) {
            long began = DrawStats.begin(d);
            drawPanel(d, current, mouseX, mouseY);
            DrawStats.end(d, began);
        } else {
            drawPanel(d, current, mouseX, mouseY);
        }
    }

    private void drawPanel(Draw d, PanelComponent current, int mouseX, int mouseY) {
        boolean scaled = this.scale != 1F;
        if (scaled) {
            d.push(0, 0, this.scale);
            mouseX = (int) Math.floor(mouseX / this.scale);
            mouseY = (int) Math.floor(mouseY / this.scale);
        }
        drawLanded(d, current, mouseX, mouseY);
        if (scaled) {
            d.pop();
        }
    }

    /** Tab, panel, then the tooltips once the panel has landed. */
    private void drawLanded(Draw d, PanelComponent current, int mouseX, int mouseY) {
        int[] off = slideOffset(current);
        boolean moved = off[0] != 0 || off[1] != 0;
        if (moved) {
            d.push(off[0], off[1], 1F);
            mouseX -= off[0];
            mouseY -= off[1];
        }
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        // A tab inside the panel's header goes over the face, or the face would hide it.
        boolean inHeader = ThemeTab.inHeader(current.bounds());
        if (!inHeader) {
            this.host.drawTab(d, current.theme(), current.bounds(), mouseX, mouseY);
        }
        current.drawBase(d, mouseX, mouseY, this.host.frame());
        if (this.subtitlesDue) {
            this.subtitlesDue = false;
            this.subtitles.run();
        }
        current.drawOverlay(d, mouseX, mouseY, this.host.frame());
        if (inHeader) {
            this.host.drawTab(d, current.theme(), current.bounds(), mouseX, mouseY);
        }
        if (moved) {
            d.pop();
            return;
        }
        current.drawTooltip(d, mouseX, mouseY);
        this.host.drawTabTip(d, current.theme(), current.bounds(), mouseX, mouseY);
    }

    /** Where the panel still is from its place while it glides in; {0, 0} once it has landed. */
    private int[] slideOffset(PanelComponent current) {
        if (this.slide == null) {
            return new int[]{0, 0};
        }
        this.slideDrawn = true;
        int[] off = offset(this.slide, current);
        if (!this.slide.moving()) {
            this.slide = null;
        }
        return off;
    }

    /** A mouse point in the panel's coordinates: unscaled, then moved by the glide still under way without ending it. */
    public double[] toPanel(PanelComponent current, double mx, double my) {
        mx /= this.scale;
        my /= this.scale;
        if (this.slide == null || !this.slideDrawn || current == null) {
            return new double[]{mx, my};
        }
        int[] off = offset(this.slide, current);
        return new double[]{mx - off[0], my - off[1]};
    }

    /** A quarter of the panel's size away at the start, as {x, y}. */
    private static int[] offset(Glide glide, PanelComponent current) {
        Box b = current.bounds();
        return new int[]{Math.round(glide.offsetX(b.w() / 4F)), Math.round(glide.offsetY(b.h() / 4F))};
    }

    public ItemView itemUnderMouse(PanelComponent current) {
        return current == null ? null : ItemSource.under(current, this.mouseX, this.mouseY);
    }

    public List<Box> extraAreas(PanelComponent current) {
        if (current == null) {
            return List.of();
        }
        List<Box> areas = ScreenAreas.outside(current, null);
        if (this.scale == 1F) {
            return areas;
        }
        List<Box> out = new ArrayList<>(areas.size());
        for (Box b : areas) {
            out.add(toScreen(b));
        }
        return out;
    }

    public List<ItemDropTarget.Drop> dropTargets(PanelComponent current) {
        if (current == null) {
            return List.of();
        }
        List<ItemDropTarget.Drop> drops = ItemDropTarget.all(current);
        if (this.scale == 1F) {
            return drops;
        }
        float s = this.scale;
        List<ItemDropTarget.Drop> out = new ArrayList<>(drops.size());
        for (ItemDropTarget.Drop drop : drops) {
            out.add(new ItemDropTarget.Drop(toScreen(drop.area()),
                    (x, y) -> drop.contains((int) Math.floor(x / s), (int) Math.floor(y / s)),
                    drop::fits, drop::acceptDrop));
        }
        return out;
    }

    /** A panel box in the game's GUI coordinates, grown to whole pixels. */
    private Box toScreen(Box b) {
        int x = (int) Math.floor(b.x() * this.scale);
        int y = (int) Math.floor(b.y() * this.scale);
        int right = (int) Math.ceil((b.x() + b.w()) * this.scale);
        int bottom = (int) Math.ceil((b.y() + b.h()) * this.scale);
        return new Box(b.name(), x, y, right - x, bottom - y);
    }

    public void tick(PanelComponent current) {
        if (current != null) {
            current.tickAll();
        }
    }

    public boolean mouseClicked(PanelComponent current, double mx, double my, int gameButton) {
        if (current != null && current.capturing() && current.rawKey(KeyPress.mouse(gameButton))) {
            return true;
        }
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        if (button < 0) {
            return false;
        }
        double[] at = toPanel(current, mx, my);
        if (current != null && current.mouseClicked(at[0], at[1], button)) {
            return true;
        }
        return current != null && this.host.clickTab(current.theme(), current.bounds(), at[0], at[1]);
    }

    public void mouseReleased(PanelComponent current, double mx, double my, int gameButton) {
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        if (current != null && button >= 0) {
            double[] at = toPanel(current, mx, my);
            current.mouseReleased(at[0], at[1], button);
        }
    }

    public boolean mouseDragged(PanelComponent current, double mx, double my, int gameButton, double dx, double dy) {
        int button = KeyRouter.button(gameButton, Platform.keyCodes());
        double[] at = toPanel(current, mx, my);
        return current != null && button >= 0
                && current.mouseDragged(at[0], at[1], button, dx / this.scale, dy / this.scale);
    }

    public boolean mouseScrolled(PanelComponent current, double mx, double my, double scrollY) {
        double[] at = toPanel(current, mx, my);
        return current != null && current.mouseScrolled(at[0], at[1], scrollY);
    }

    public boolean keyPressed(PanelComponent current, KeyStroke stroke) {
        return current != null && this.host.keyPressed(current, stroke);
    }

    public boolean keyReleased(PanelComponent current, KeyStroke stroke) {
        return current != null && this.host.keyReleased(current, stroke);
    }

    /** A controller's back button reaches the screen's {@code onClose} without a key: it closes an open overlay first. */
    public boolean closeOverlay(PanelComponent current) {
        return current != null && current.closeOverlay();
    }

    /** The screen Escape goes back to, untyped since each game version has its own screen class; null closes. */
    public Object parent;

    /**
     * Escape: closes an open overlay, else hands {@link #parent} to {@code show}; false when there is neither, so
     * the screen closes the game's way.
     */
    public boolean closeOrReturn(PanelComponent current, java.util.function.Consumer<Object> show) {
        if (closeOverlay(current)) {
            return true;
        }
        if (this.parent == null) {
            return false;
        }
        show.accept(this.parent);
        return true;
    }

    public boolean charTyped(PanelComponent current, int codepoint) {
        return current != null && current.charTyped(codepoint);
    }

    /** The theme page only steps away: the panel comes back, so it is not closing. */
    public void removed(PanelComponent current) {
        if (current != null && !this.host.away()) {
            current.closingAll();
        }
    }
}
