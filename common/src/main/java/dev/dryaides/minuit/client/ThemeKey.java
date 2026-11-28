package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.port.mc.GameScreens;
import dev.dryaides.minuit.widget.FootprintGridComponent;
import net.minecraft.client.KeyMapping;

import java.util.Arrays;
import java.util.List;

/** The game key that opens the theme page, unbound until the player binds it. */
public final class ThemeKey {

    public static final KeyMapping KEY = ThemeKeyMapping.create("key.minuit.themes", -1);
    /** Turns the piece carried over a footprint grid a quarter; R by default. */
    public static final KeyMapping TURN = ThemeKeyMapping.create("key.minuit.turn", 82);
    /** Opens the HUD editor on every mod's parts, unbound until the player binds it. */
    public static final KeyMapping EDIT_HUD = ThemeKeyMapping.create("key.minuit.edit_hud", -1);
    /** Turns the colour inspect card on and off in a minuit screen; unbound until the player binds it. */
    public static final KeyMapping INSPECT = ThemeKeyMapping.create("key.minuit.inspect", -1);
    public static final List<KeyMapping> KEYS = Arrays.asList(KEY, TURN, EDIT_HUD, INSPECT);

    static {
        FootprintGridComponent.turnKey(code -> MinuitKeys.matches(TURN, code));
        dev.dryaides.minuit.widget.ColorInspect.inspectKey(code -> MinuitKeys.matches(INSPECT, code));
        dev.dryaides.minuit.widget.ColorInspect.keyNames(code -> GameScreens.keyboard().getOrCreate(code).getDisplayName().getString());
        dev.dryaides.minuit.internal.ContainerLogic.buttons(MinuitMenuScreens::button);
    }

    private ThemeKey() {
    }

    public static void tick() {
        while (KEY.consumeClick()) {
            if (GameScreens.current() == null) {
                MinuitScreen.show(new ThemeScreen(null, ContainerTab.THEME_ID));
            }
        }
        while (EDIT_HUD.consumeClick()) {
            if (GameScreens.current() == null) {
                MinuitScreen.show(new HudEditScreen(null));
            }
        }
    }
}
