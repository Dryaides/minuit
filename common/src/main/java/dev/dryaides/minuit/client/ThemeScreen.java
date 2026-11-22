package dev.dryaides.minuit.client;

import dev.dryaides.minuit.PanelComponent;
import dev.dryaides.minuit.SettingsModel;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.ThemePickerPanel;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.internal.ClientConfigFile;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

/**
 * The theme page over a mod's screen, setting the look of that mod's screens. A pick is saved and the page is drawn again in it at once;
 * Escape or the back arrow goes back to {@code parent}, which the game builds again, so it shows
 * the pick too. The cross closes everything, except a container screen under the page: the player
 * goes back to it, its menu and carried stack as they were.
 *
 * <p>Client only.
 */
public final class ThemeScreen extends MinuitScreen {

    private final @Nullable Screen parent;
    private final String ownThemeId;
    /** Kept across the pages built after each pick: same tab, same scroll, one "Undo changes". */
    private final SettingsModel model = new SettingsModel();

    /** @param ownThemeId the id the opening mod's screens use with {@code Themes.byId}: the mod whose look the page sets */
    public ThemeScreen(@Nullable Screen parent, String ownThemeId) {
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
        // The game's own screens wear the look of minuit's page, the one the theme tab on them opens.
        boolean wholeGame = WholeGame.supported() && ContainerTab.THEME_ID.equals(this.ownThemeId);
        ThemePickerPanel page = new ThemePickerPanel(words(), ThemePickerPanel.left(screenWidth),
                ThemePickerPanel.top(screenHeight),
                own, MinuitClient.themeChoices().forMod(own.id()), picked -> {
            MinuitClient.themeChoice(own.id(), picked);
            rebuildPanel();
        }, picked -> {
            MinuitClient.themeChoiceEveryMod(picked);
            rebuildPanel();
        }, this::closeAll, this.parent == null ? null : this::onClose, () -> show(new DemoScreen(this, this.ownThemeId)),
                this.model);
        page.modsUsingMinuit(modId -> show(new ThemeScreen(this, modId)));
        page.itemTips(MinuitClient.itemTips(), MinuitClient::itemTips);
        if (dev.dryaides.minuit.internal.GameToasts.served()) {
            page.gameToasts(MinuitClient.gameToasts(), MinuitClient::gameToasts);
        }
        page.toastLeave(MinuitClient.toastLeave(), MinuitClient::toastLeave);
        page.chatBubbles(MinuitClient.chatBubbles(), MinuitClient::chatBubbles);
        page.chatBubbleMax(MinuitClient.chatBubbleMax(), ClientConfigFile.Settings.CHAT_BUBBLE_MAX_MIN,
                ClientConfigFile.Settings.CHAT_BUBBLE_MAX_MAX, ClientConfigFile.Settings.CHAT_BUBBLE_MAX_DEFAULT,
                MinuitClient::chatBubbleMax);
        page.peekOnDrag(MinuitClient.peekOnDrag(), MinuitClient::peekOnDrag);
        if (wholeGame) {
            page.wholeGame(MinuitClient.wholeGame(), MinuitClient::wholeGame);
            if (dev.dryaides.minuit.internal.BedrockHotbar.served()) {
                page.bedrockHotbar(MinuitClient.bedrockHotbar(), MinuitClient::bedrockHotbar);
            }
        }
        page.background(MinuitClient.background().id(), MinuitClient::background);
        page.faceOpacity(MinuitClient.faceOpacity(), ClientConfigFile.Settings.FACE_OPACITY_MIN,
                ClientConfigFile.Settings.FACE_OPACITY_MAX, ClientConfigFile.Settings.FACE_OPACITY_DEFAULT,
                MinuitClient::faceOpacity);
        page.fullScreenBlur(MinuitClient.fullScreenBlur(), MinuitClient::fullScreenBlur);
        page.fullScreenDim(MinuitClient.fullScreenDim(), ClientConfigFile.Settings.FULL_SCREEN_DIM_MIN,
                ClientConfigFile.Settings.FULL_SCREEN_DIM_MAX, ClientConfigFile.Settings.FULL_SCREEN_DIM_DEFAULT,
                MinuitClient::fullScreenDim);
        // A new scale changes the screen's size in panel pixels: init runs again, on the same model.
        page.uiScale(MinuitClient.uiScaleSteps(), steps -> {
            MinuitClient.uiScaleSteps(steps);
            show(this);
        });
        return page.centredIn(screenWidth, screenHeight);
    }

    private void closeAll() {
        WholeGame.refresh();
        if (this.parent instanceof AbstractContainerScreen<?>) {
            show(this.parent);
        } else {
            show(null);
        }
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
