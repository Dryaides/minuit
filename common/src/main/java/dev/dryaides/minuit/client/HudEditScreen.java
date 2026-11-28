package dev.dryaides.minuit.client;

import dev.dryaides.minuit.widget.HudEditor;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.FeatureAsks;

/**
 * minuit's HUD editor over the world and the game's HUD: no background, the single player game paused. Done or Cancel
 * goes back to the screen set with {@code parent}, or closes.
 */
public final class HudEditScreen extends MinuitScreen {

    private final String focus;
    private HudEditor editor;

    /** @param focus the mod whose parts the editor opens on; null for every mod */
    public HudEditScreen(String focus) {
        super("minuit.hud.title");
        this.focus = focus;
    }

    @Override
    protected boolean showsThemeTab() {
        return false;
    }

    @Override
    protected boolean drawsBackground() {
        return false;
    }

    @Override
    protected boolean pauses() {
        return true;
    }

    @Override
    protected PanelComponent build(int screenWidth, int screenHeight) {
        // A resize builds a new editor that still cancels back to the places of the opening.
        this.editor = new HudEditor(Themes.byId(ContainerTab.THEME_ID), words(), screenWidth, screenHeight, uiScale(),
                this.editor == null ? null : this.editor.opened(), this.focus, FeatureAsks::nameOf, super::onClose);
        return this.editor;
    }

    @Override
    public void onClose() {
        if (this.panel != null && this.panel.closeOverlay()) {
            return;
        }
        if (this.editor != null) {
            this.editor.cancel();
        } else {
            super.onClose();
        }
    }
}
