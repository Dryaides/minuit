package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.widget.FullScreenPanel;
import dev.dryaides.minuit.theme.ScreenBackground;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.client.MinuitClient;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.Glide;
import dev.dryaides.minuit.widget.ItemDropTarget;
import dev.dryaides.minuit.widget.ItemSource;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.KeyPress;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.ScreenAreas;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.widget.TabsComponent;
import dev.dryaides.minuit.internal.ThemeTab;
import dev.dryaides.minuit.internal.port.KeyStroke;
import dev.dryaides.minuit.internal.port.Platform;

import java.util.ArrayList;
import java.util.List;

public final class ScreenLogic {

    private final HostCore host;
    private Glide slide;
    private boolean slideDrawn;
    private double mouseX = -1;
    private double mouseY = -1;
    private float scale = 1F;

    public ScreenLogic(HostCore host) {
        this.host = host;
    }

    public void slideFrom(Slide from) {
        this.slide = new Glide(from, TabsComponent.SLIDE_MS);
        this.slide.replay();
        this.slideDrawn = false;
    }

    public void scale(boolean follows, int gameGuiScale, int screenWidth, int screenHeight) {
        this.scale = follows
                ? UiScale.factor(gameGuiScale, HostState.uiScaleSteps(), screenWidth, screenHeight)
                : 1F;
    }

    public float scale() {
        return this.scale;
    }

    public int logical(int size) {
        return (int) (size / this.scale);
    }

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

    public void subtitles(Runnable draw) {
        this.subtitles = draw;
    }

    static FullScreen.Look look(PanelComponent current) {
        if (current instanceof FullScreenPanel panel) {
            return panel.look();
        }
        if (current instanceof SettingsPanel panel && panel.fullScreen()) {
            return panel.look();
        }
        return FullScreen.Look.NONE;
    }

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

    public double[] toPanel(PanelComponent current, double mx, double my) {
        mx /= this.scale;
        my /= this.scale;
        if (this.slide == null || !this.slideDrawn || current == null) {
            return new double[]{mx, my};
        }
        int[] off = offset(this.slide, current);
        return new double[]{mx - off[0], my - off[1]};
    }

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

    public boolean closeOverlay(PanelComponent current) {
        return current != null && current.closeOverlay();
    }

    /** The screen Escape goes back to, untyped since each game version has its own screen class; null closes. */
    public Object parent;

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

    public void removed(PanelComponent current) {
        if (current != null && !this.host.away()) {
            current.closingAll();
        }
    }
}
