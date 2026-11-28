package dev.dryaides.minuit.client;

import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.ServerPlayerList;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;

import javax.annotation.Nullable;

/**
 * The theme page over a mod's screen, setting the look of that mod's screens. A pick is saved and the page is drawn again in it at once;
 * Escape or the back arrow goes back to {@code parent}, which the game builds again, so it shows
 * the pick too. The cross closes everything, except a container screen under the page: the player
 * goes back to it.
 */
public final class ThemeScreen extends MinuitScreen {

    private final @Nullable GuiScreen parent;
    private final String ownThemeId;

    /** @param ownThemeId the id the opening mod's screens use with {@code Themes.byId}: the mod whose look the page sets */
    public ThemeScreen(@Nullable GuiScreen parent, String ownThemeId) {
        super("minuit.picker.title");
        this.parent = parent;
        this.ownThemeId = ownThemeId;
    }

    @Override
    protected boolean showsThemeTab() {
        return false;
    }

    @Override
    protected PanelComponent build(int screenWidth, int screenHeight) {
        Theme own = Themes.registered(this.ownThemeId);
        ThemePickerPanel page = new ThemePickerPanel(words(), ThemePickerPanel.left(screenWidth), ThemePickerPanel.top(screenHeight),
                own, MinuitClient.themeChoices().forMod(own.id()), picked -> {
            MinuitClient.themeChoice(own.id(), picked);
            rebuildPanel();
        }, !ContainerTab.THEME_ID.equals(this.ownThemeId) ? null : picked -> {
            MinuitClient.applyEverywhere(picked);
            rebuildPanel();
        }, this::closeAll, this.parent == null ? null : this::onClose, () -> show(new DemoScreen(this, this.ownThemeId)));
        page.itemTips(MinuitClient.itemTips(), MinuitClient.inherited(dev.dryaides.minuit.internal.ItemTips.KEY),
                MinuitClient.sourceOf(dev.dryaides.minuit.internal.ItemTips.KEY), MinuitClient::itemTips);
        if (dev.dryaides.minuit.internal.GameToasts.served()) {
            page.gameToasts(MinuitClient.gameToasts(), MinuitClient.inherited(dev.dryaides.minuit.internal.GameToasts.KEY),
                    MinuitClient.sourceOf(dev.dryaides.minuit.internal.GameToasts.KEY), MinuitClient::gameToasts);
        }
        // The game's own screens wear the look of minuit's page, the one the theme tab on them opens.
        if (WholeGame.supported() && ContainerTab.THEME_ID.equals(this.ownThemeId)) {
            page.wholeGame(MinuitClient.wholeGame(), MinuitClient.inherited(WholeGame.KEY),
                    MinuitClient.sourceOf(WholeGame.KEY), MinuitClient::wholeGame);
        }
        page.themeTab(MinuitClient.containerTab().shown(), MinuitClient.inherited(ContainerTab.KEY).shown(),
                        MinuitClient.sourceOf(ContainerTab.KEY), MinuitClient::themeTab)
                .playerList(MinuitClient.playerList(), MinuitClient.inherited(ServerPlayerList.KEY),
                        MinuitClient.sourceOf(ServerPlayerList.KEY), MinuitClient::playerList);
        if (ContainerTab.THEME_ID.equals(this.ownThemeId)) {
            page.modsUsingMinuit(MinuitClient.askingMods(), (id, on) -> {
                MinuitClient.themedMod(id, on);
                rebuildPanel();
            }, (id, on) -> {
                MinuitClient.grantMod(id, on);
                rebuildPanel();
            }, id -> show(new HudEditScreen(id).parent(this)));
            new dev.dryaides.minuit.widget.HelpPage("minuit", dev.dryaides.minuit.internal.MinuitVersion.VERSION)
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.DISCORD, "https://discord.gg/Bfv7eMeZcE")
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.WIKI, "https://minuit.dryaides.com/")
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.BUG_REPORT, "https://github.com/Dryaides/minuit/issues")
                    .changed(MinuitClient::changedSettings)
                    .addTo(page, words());
        }
        return page;
    }

    private void closeAll() {
        WholeGame.refresh();
        show(this.parent instanceof GuiContainer ? this.parent : null);
    }

    @Override
    public void onClose() {
        if (this.panel != null && this.panel.closeOverlay()) {
            return;
        }
        WholeGame.refresh();
        show(this.parent);
    }
}
