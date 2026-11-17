package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.port.mc.GameScreens;
import net.minecraft.client.KeyMapping;

/** The game key that opens the theme page, unbound until the player binds it. Client only; each loader registers it and calls {@link #tick}. */
public final class ThemeKey {

    public static final KeyMapping KEY = ThemeKeyMapping.create("key.minuit.themes");

    private ThemeKey() {
    }

    public static void tick() {
        while (KEY.consumeClick()) {
            if (GameScreens.current() == null) {
                MinuitScreen.show(new ThemeScreen(null, ContainerTab.THEME_ID));
            }
        }
    }
}
