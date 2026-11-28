package dev.dryaides.minuit.dev;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.gui.screens.MenuScreens;

/** Dev only: binds the dev menu type to its screen and registers the client command {@code /minuit_devhud} and {@code /minuit_devgraph}. */
public final class FabricDevClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(DevMenus.TYPE, DevSlotScreen::new);
        MenuScreens.register(DevMenus.FOOTPRINT_TYPE, DevFootprintScreen::new);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                {
                    dispatcher.register(DevHud.command());
                    dispatcher.register(DevGraph.command());
                });
    }
}
