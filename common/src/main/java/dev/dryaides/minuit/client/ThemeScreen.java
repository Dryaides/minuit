package dev.dryaides.minuit.client;

import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.ThemePickerPanel;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.ChatBubbles;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.GameArea;
import dev.dryaides.minuit.internal.ServerPlayerList;
import dev.dryaides.minuit.internal.WholeGame;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

/**
 * The theme page over a mod's screen, setting the look of that mod's screens. A pick is saved and the page is drawn again in it at once;
 * Escape or the back arrow goes back to {@code parent}, which the game builds again, so it shows
 * the pick too. The cross closes everything, except a container screen under the page: the player
 * goes back to it, its menu and carried stack as they were.
 */
public final class ThemeScreen extends MinuitScreen {

    private final @Nullable Screen parent;
    private final String ownThemeId;
    /** The game area whose own theme the page picks, or null for the page of a mod's look. */
    private final @Nullable GameArea area;
    /** Kept across the pages built after each pick: same tab, same scroll, one "Undo changes". */
    private final SettingsModel model = new SettingsModel();

    /** @param ownThemeId the id the opening mod's screens use with {@code Themes.byId}: the mod whose look the page sets */
    public ThemeScreen(@Nullable Screen parent, String ownThemeId) {
        this(parent, ownThemeId, null);
    }

    /** The page of {@code area}'s own theme over {@code parent}, minuit's page: a pick is the area's, not minuit's. */
    private ThemeScreen(@Nullable Screen parent, String ownThemeId, @Nullable GameArea area) {
        super("minuit.picker.title");
        this.parent = parent;
        this.ownThemeId = ownThemeId;
        this.area = area;
    }

    @Override
    protected boolean showsThemeTab() {
        return false;
    }

    @Override
    protected PanelComponent build(int screenWidth, int screenHeight) {
        Theme own = Themes.registered(this.ownThemeId);
        if (this.area != null) {
            GameArea a = this.area;
            GameArea.Pick now = MinuitClient.areaPick(a);
            ThemePickerPanel page = new ThemePickerPanel(words(), ThemePickerPanel.left(screenWidth),
                    ThemePickerPanel.top(screenHeight), own,
                    now != null && now.choice() != null ? now.choice() : MinuitClient.themeChoices().forMod(own.id()),
                    picked -> {
                        MinuitClient.areaPick(a, GameArea.Pick.of(picked));
                        rebuildPanel();
                    }, null, this::closeAll, this::onClose, null, this.model);
            page.footer(page.areaName(a));
            return page;
        }
        // The game's own screens wear the look of minuit's page, the one the theme tab on them opens.
        boolean wholeGame = WholeGame.supported() && ContainerTab.THEME_ID.equals(this.ownThemeId);
        ThemePickerPanel page = new ThemePickerPanel(words(), ThemePickerPanel.left(screenWidth),
                ThemePickerPanel.top(screenHeight),
                own, MinuitClient.themeChoices().forMod(own.id()), picked -> {
            MinuitClient.themeChoice(own.id(), picked);
            rebuildPanel();
        }, !ContainerTab.THEME_ID.equals(this.ownThemeId) ? null : picked -> {
            MinuitClient.applyEverywhere(picked);
            rebuildPanel();
        }, this::closeAll, this.parent == null ? null : this::onClose, () -> show(new DemoScreen(this, this.ownThemeId)),
                this.model);
        boolean minuitPage = ContainerTab.THEME_ID.equals(this.ownThemeId);
        page.itemTips(MinuitClient.itemTips(), MinuitClient.inherited(dev.dryaides.minuit.internal.ItemTips.KEY),
                MinuitClient.sourceOf(dev.dryaides.minuit.internal.ItemTips.KEY), MinuitClient::itemTips);
        if (minuitPage) {
            area(page, GameArea.TOOLTIPS);
        }
        if (dev.dryaides.minuit.internal.GameToasts.served()) {
            page.gameToasts(MinuitClient.gameToasts(), MinuitClient.inherited(dev.dryaides.minuit.internal.GameToasts.KEY),
                    MinuitClient.sourceOf(dev.dryaides.minuit.internal.GameToasts.KEY), MinuitClient::gameToasts);
            if (minuitPage) {
                area(page, GameArea.TOASTS);
            }
        }
        page.toastLeave(MinuitClient.toastLeave(), MinuitClient::toastLeave);
        page.chatBubbles(MinuitClient.chatBubbles(), MinuitClient.inherited(ChatBubbles.KEY),
                MinuitClient.sourceOf(ChatBubbles.KEY), MinuitClient::chatBubbles);
        page.chatBubbleMax(MinuitClient.chatBubbleMax(), ChatBubbles.STACK_MIN,
                ChatBubbles.STACK_MAX, ChatBubbles.STACK_DEFAULT,
                MinuitClient::chatBubbleMax);
        page.peekOnDrag(MinuitClient.peekOnDrag(), MinuitClient::peekOnDrag);
        if (wholeGame) {
            page.wholeGame(MinuitClient.wholeGame(), MinuitClient.inherited(WholeGame.KEY),
                    MinuitClient.sourceOf(WholeGame.KEY), MinuitClient::wholeGame);
            for (GameArea a : GameArea.values()) {
                if (a.wholeGame()) {
                    area(page, a);
                }
            }
            if (dev.dryaides.minuit.internal.BedrockHotbar.served()) {
                page.bedrockHotbar(MinuitClient.bedrockHotbar(), MinuitClient.inherited(dev.dryaides.minuit.internal.BedrockHotbar.KEY),
                        MinuitClient.sourceOf(dev.dryaides.minuit.internal.BedrockHotbar.KEY), MinuitClient::bedrockHotbar);
            }
        }
        page.themeTab(MinuitClient.containerTab().shown(), MinuitClient.inherited(ContainerTab.KEY).shown(),
                MinuitClient.sourceOf(ContainerTab.KEY), MinuitClient::themeTab);
        page.playerList(MinuitClient.playerList(), MinuitClient.inherited(ServerPlayerList.KEY),
                MinuitClient.sourceOf(ServerPlayerList.KEY), MinuitClient::playerList);
        page.background(MinuitClient.background().id(), MinuitClient::background);
        page.faceOpacity(MinuitClient.faceOpacity(), dev.dryaides.minuit.internal.HostState.FACE_OPACITY_MIN,
                dev.dryaides.minuit.internal.HostState.FACE_OPACITY_MAX, dev.dryaides.minuit.internal.HostState.FACE_OPACITY_DEFAULT,
                MinuitClient::faceOpacity);
        page.fullScreenBlur(MinuitClient.fullScreenBlur(), MinuitClient::fullScreenBlur);
        page.fullScreenDim(MinuitClient.fullScreenDim(), dev.dryaides.minuit.internal.HostState.FULL_SCREEN_DIM_MIN,
                dev.dryaides.minuit.internal.HostState.FULL_SCREEN_DIM_MAX, dev.dryaides.minuit.internal.HostState.FULL_SCREEN_DIM_DEFAULT,
                MinuitClient::fullScreenDim);
        // A new scale changes the screen's size in panel pixels: init runs again, on the same model.
        page.uiScale(MinuitClient.uiScaleSteps(), steps -> {
            MinuitClient.uiScaleSteps(steps);
            show(this);
        });
        if (minuitPage) {
            page.modsUsingMinuit(MinuitClient.askingMods(), (id, on) -> {
                MinuitClient.themedMod(id, on);
                rebuildPanel();
            }, (id, on) -> {
                MinuitClient.grantMod(id, on);
                rebuildPanel();
            }, id -> show(new HudEditScreen(id).parent(this)), modId -> show(new ThemeScreen(this, modId)));
            page.playerColours(this::rebuildPanel, MinuitClient::exportColors,
                    () -> ThemeKey.INSPECT.getTranslatedKeyMessage().getString());
            // Links from minuit's README and mod metadata; minuit takes no donations, so that row stays out.
            new dev.dryaides.minuit.widget.HelpPage("minuit", dev.dryaides.minuit.internal.MinuitVersion.VERSION)
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.DISCORD, "https://discord.gg/Bfv7eMeZcE")
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.WIKI, "https://minuit.dryaides.com/")
                    .link(dev.dryaides.minuit.widget.HelpPage.Link.BUG_REPORT, "https://github.com/Dryaides/minuit/issues")
                    .changed(MinuitClient::changedSettings)
                    .addTo(page, words());
        }
        return page.centredIn(screenWidth, screenHeight);
    }

    /** {@code area}'s row: its pick, the modpack's under it, and "Edit" opening the area's own picker. */
    private void area(ThemePickerPanel page, GameArea area) {
        page.gameArea(area, MinuitClient.areaPick(area), MinuitClient.areaPackPick(area),
                MinuitClient.areaPackSets(area), pick -> MinuitClient.areaPick(area, pick),
                () -> show(new ThemeScreen(this, this.ownThemeId, area)));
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
