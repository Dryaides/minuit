package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ItemDropTarget;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.Slide;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ScreenLogic;
import dev.dryaides.minuit.mixin.client.GuiSubtitlesAccessor;
import dev.dryaides.minuit.port.mc.GameInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The body {@link MinuitScreen} shares between 1.21.1 and 1.20.1; each version adds only what differs. */
abstract class MinuitScreenBody extends Screen {

    protected PanelComponent panel;
    protected final ScreenHost host = new ScreenHost(this);

    {
        this.host.themeTab(this::showsThemeTab);
    }
    final ScreenLogic logic = new ScreenLogic(this.host);
    /** The graphics of the frame being drawn, for the subtitles ScreenLogic asks for in the middle of it. */
    private GuiGraphics frame;

    {
        this.logic.subtitles(this::drawSubtitles);
    }

    MinuitScreenBody(Component title) {
        super(title);
    }

    void slideFrom(Slide from) {
        this.logic.slideFrom(from);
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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        if (this.panel != null) {
            this.frame = graphics;
            this.logic.draw(new GuiDraw(graphics), this.panel, mouseX, mouseY, drawsBackground() ? MinuitClient.background() : null, this.width, this.height);
            this.frame = null;
        }
    }

    /**
     * The HUD drew the subtitles before this screen, so a full-screen panel's dim and face cover them: they are drawn
     * again over the face, at the game's scale and at the face's depth, so the panel's popups still cover them.
     */
    private void drawSubtitles() {
        Minecraft mc = this.minecraft;
        if (this.frame == null || mc == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        GuiGraphics g = this.frame;
        g.flush();
        float depth = g.pose().last().pose().m32();
        g.pose().pushPose();
        g.pose().last().pose().identity().translate(0F, 0F, depth);
        ((GuiSubtitlesAccessor) mc.gui).minuit$subtitleOverlay().render(g);
        g.flush();
        g.pose().popPose();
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return this.logic.mouseClicked(this.panel, mouseX, mouseY, button)
                || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.logic.mouseReleased(this.panel, mouseX, mouseY, button);
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return this.logic.mouseDragged(this.panel, mouseX, mouseY, button, dx, dy)
                || super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        return this.logic.keyPressed(this.panel, GameInput.stroke(key, scancode))
                || super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scancode, int modifiers) {
        return this.logic.keyReleased(this.panel, GameInput.stroke(key, scancode))
                || super.keyReleased(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        return this.logic.charTyped(this.panel, typed) || super.charTyped(typed, modifiers);
    }

    @Override
    public void onClose() {
        if (!this.logic.closeOrReturn(this.panel, s -> Minecraft.getInstance().setScreen((Screen) s))) {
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
