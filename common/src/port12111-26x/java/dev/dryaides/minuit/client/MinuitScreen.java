package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ItemDropTarget;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ScreenLogic;
import dev.dryaides.minuit.internal.ScreenSlot;
import dev.dryaides.minuit.internal.port.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * A plain screen hosting one {@link PanelComponent}: everything the panel cannot do without the game, which
 * is the mouse, the keyboard, the clipboard, the tick, the sound cues, the frame clock and the theme tab ({@link ScreenHost}). A mod's own screen extends it and
 * builds its panel in {@link #build}; it never draws anything itself.
 */
public abstract class MinuitScreen extends Screen {

    /** A screen that takes a fresh page from the server while it stays open on the same thing. */
    public interface Refreshable<P> extends ScreenSlot.Page<P> {

        @Override
        boolean isSame(P page);

        void refresh(P page);
    }

    /**
     * The one open screen of a kind, so a fresh page finds it without asking Minecraft which screen
     * is up: the answer differs between 26.1.2 and 26.2. Set in {@code init},
     * cleared in {@code removed}, both on the render thread.
     */
    public static final class Open<P, S extends Refreshable<P>> extends ScreenSlot<P, S> {

        // Overridden so the descriptors stay on Refreshable.
        @Override
        public void set(S opened) {
            super.set(opened);
        }

        @Override
        public void clear(S closing) {
            super.clear(closing);
        }

        @Override
        public S get() {
            return super.get();
        }

        /** The open screen when it shows the same thing as {@code page}, or null. */
        @Override
        public S showing(P page) {
            return super.showing(page);
        }
    }

    protected PanelComponent panel;
    protected final ScreenHost host = new ScreenHost(this);

    {
        this.host.themeTab(this::showsThemeTab);
    }
    private final ScreenLogic logic = new ScreenLogic(this.host);

    {
        this.logic.subtitles(dev.dryaides.minuit.port.mc.GameScreens::extractDeferredSubtitles);
    }

    public MinuitScreen parent(Screen parent) { this.logic.parent = parent; return this; }

    protected MinuitScreen(Component title) {
        super(title);
    }

    protected MinuitScreen(String titleKey) {
        super(Component.translatable(titleKey));
    }

    /** The player's language, for a panel's texts. */
    protected static Words words() {
        return I18n::get;
    }

    /** Runs {@code task} on the render thread, where a packet handler opens or updates a screen. */
    protected static void onGameThread(Runnable task) {
        Platform.screens().onGameThread(task);
    }

    /** Opens {@code screen}, or closes the current one for null, the way this game version wants it; call this rather than {@code Minecraft.setScreen}. */
    public static void show(@org.jetbrains.annotations.Nullable Screen screen) {
        dev.dryaides.minuit.port.mc.GameScreens.show(screen);
    }

    /**
     * Opens {@code screen} with its panel gliding in from {@code from} ({@link Slide}): a menu tab that
     * opens another screen. A screen that is not a {@code MinuitScreen} opens at once.
     */
    public static void show(Screen screen, Slide from) {
        if (screen instanceof MinuitScreen next) {
            next.logic.slideFrom(from);
        }
        show(screen);
    }

    protected static boolean singleplayer() {
        return Platform.screens().singleplayer();
    }

    /** False hides the theme tab beside the panel; read on every frame and click. */
    protected boolean showsThemeTab() {
        return true;
    }

    /**
     * False keeps the world in view behind the panel, whatever background the player picked: no minuit
     * background, no dim, no blur. Read on every frame.
     */
    @dev.dryaides.minuit.Incubating
    protected boolean drawsBackground() {
        return true;
    }

    /**
     * False draws the panel at the game's GUI scale, ignoring the player's minuit UI scale: for a screen whose
     * panel lines up with the game's HUD. Read on every {@code init}.
     */
    @dev.dryaides.minuit.Incubating
    protected boolean usesUiScale() {
        return true;
    }

    /** The scale the panel draws at over the game's GUI scale; 1 when the screen draws at the game's. */
    @dev.dryaides.minuit.Incubating
    protected float uiScale() {
        return this.logic.scale();
    }

    /** A game mouse x in the panel's coordinates, with the scale and the slide in offset the panel uses. */
    @dev.dryaides.minuit.Incubating
    protected double panelX(double gameX) {
        return this.logic.toPanel(this.panel, gameX, 0)[0];
    }

    /** A game mouse y in the panel's coordinates, with the scale and the slide in offset the panel uses. */
    @dev.dryaides.minuit.Incubating
    protected double panelY(double gameY) {
        return this.logic.toPanel(this.panel, 0, gameY)[1];
    }

    /** Called on every {@code init}, which the game runs again on a resize. */
    protected abstract PanelComponent build(int screenWidth, int screenHeight);

    /** Builds the panel again at the current size, as {@code init} does: call it after a change the panel shows. */
    protected final void rebuildPanel() {
        this.panel = build(this.logic.logical(this.width), this.logic.logical(this.height));
    }

    @Override
    protected void init() {
        super.init();
        this.host.init();
        HostState.framebuffer(this.minecraft.getWindow().getWidth(), this.minecraft.getWindow().getHeight());
        this.logic.scale(usesUiScale(), (int) this.minecraft.getWindow().getGuiScale(), this.width, this.height);
        this.panel = build(this.logic.logical(this.width), this.logic.logical(this.height));
    }

    /**
     * The game defers its subtitles only under an in-game screen; a full-screen panel needs them deferred so
     * ScreenLogic can draw them over its face. The game reads this nowhere else: the background is overridden below.
     */
    @Override
    public boolean isInGameUi() {
        return ScreenLogic.ownsBackdrop(this.panel) || super.isInGameUi();
    }

    /** The game's in-game dim, reached from Screen.extractBackground when the screen is in-game UI. */
    @Override
    public void extractTransparentBackground(GuiGraphicsExtractor graphics) {
        ScreenLogic.gameBackdrop(new GuiDraw(graphics), this.panel, this.minecraft.level != null,
                () -> super.extractTransparentBackground(graphics), this.width, this.height);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
        if (!drawsBackground()) {
            return;
        }
        if (!ScreenLogic.ownsBackdrop(this.panel)) {
            if (isInGameUi()) {
                super.extractBackground(graphics, mouseX, mouseY, partial);
            } else {
                ScreenLogic.gameMenuBackdrop(new GuiDraw(graphics), this.panel, this.minecraft.level != null,
                        () -> super.extractBackground(graphics, mouseX, mouseY, partial),
                        dev.dryaides.minuit.port.mc.GameScreens::extractDeferredSubtitles, this.width, this.height);
            }
            return;
        }
        if (this.minecraft.level == null) {
            this.extractPanorama(graphics, partial);
        }
        if (ScreenLogic.keepsBlur(this.panel)) {
            this.extractBlurredBackground(graphics);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
        super.extractRenderState(graphics, mouseX, mouseY, partial);
        if (this.panel != null) {
            this.logic.draw(new GuiDraw(graphics), this.panel, mouseX, mouseY, drawsBackground() ? MinuitClient.background() : null, this.width, this.height);
        }
    }

    /**
     * The item under the mouse in the panel (a display slot, a picker cell, an item icon), or null: what
     * a recipe viewer plugin reads for its R and U keys and bookmarks.
     */
    public ItemView itemUnderMouse() {
        return this.logic.itemUnderMouse(this.panel);
    }

    /** The screen rectangles of the panel, its windows and its open overlay, for a recipe viewer's exclusion zones. */
    public List<Box> extraAreas() {
        return this.logic.extraAreas(this.panel);
    }

    /** Where the panel takes an item dropped from a recipe viewer, screen coordinates. */
    public List<ItemDropTarget.Drop> dropTargets() {
        return this.logic.dropTargets(this.panel);
    }

    @Override
    public void tick() {
        super.tick();
        this.logic.tick(this.panel);
        if (GamepadPoll.tick(this.host, this.panel)) {
            onClose();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return this.logic.mouseClicked(this.panel, event.x(), event.y(), event.button())
                || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.logic.mouseReleased(this.panel, event.x(), event.y(), event.button());
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return this.logic.mouseDragged(this.panel, event.x(), event.y(), event.button(), dx, dy)
                || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.logic.mouseScrolled(this.panel, mouseX, mouseY, scrollY)
                || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return this.logic.keyPressed(this.panel, Platform.screens().stroke(event)) || super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        return this.logic.keyReleased(this.panel, Platform.screens().stroke(event)) || super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return this.logic.charTyped(this.panel, event.codepoint()) || super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (!this.logic.closeOrReturn(this.panel, s -> show((Screen) s))) {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        this.logic.removed(this.panel);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return pauses();
    }

    /** True pauses a single player game while the screen is open; false by default. */
    protected boolean pauses() {
        return false;
    }
}
