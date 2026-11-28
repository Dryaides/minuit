package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.showcase.DemoTips;
import dev.dryaides.minuit.internal.showcase.ShowcasePanel;
import net.minecraft.client.gui.screens.Screen;

@Internal
public final class DemoScreen extends MinuitScreen {

    private final Screen parent;
    private final String ownThemeId;
    private String place = ShowcasePanel.HOME;

    public DemoScreen(Screen parent, String ownThemeId) {
        super("minuit.demo.title");
        this.parent = parent;
        this.ownThemeId = ownThemeId;
        DemoTips.install("minecraft:planks");
    }

    @Override
    protected boolean showsThemeTab() {
        return this.panel != null && this.panel.fullScreen();
    }

    @Override
    protected PanelComponent build(int screenWidth, int screenHeight) {
        return ShowcasePanel.page(words(), Themes.byId(this.ownThemeId), screenWidth, screenHeight, this.place, next -> {
            this.place = next;
            rebuildPanel();
        }, this::onClose);
    }

    @Override
    public void onClose() {
        if (this.panel != null && this.panel.closeOverlay()) {
            return;
        }
        show(this.parent);
    }
}
