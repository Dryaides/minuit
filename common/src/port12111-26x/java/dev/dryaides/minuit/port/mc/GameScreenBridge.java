package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.client.ThemeScreen;
import dev.dryaides.minuit.internal.port.KeyStroke;
import dev.dryaides.minuit.internal.port.ScreenBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

final class GameScreenBridge implements ScreenBridge {

    @Override
    public void openThemePage(Object parent, String themeId) {
        GameScreens.show(new ThemeScreen((Screen) parent, themeId));
    }

    @Override
    public void openHudEditor(String modId) {
        GameScreens.show(new dev.dryaides.minuit.client.HudEditScreen(modId).parent(GameScreens.current()));
    }

    @Override
    public void onGameThread(Runnable task) {
        Minecraft.getInstance().execute(task);
    }

    @Override
    public void close() {
        GameScreens.show(null);
    }

    @Override
    public boolean singleplayer() {
        return Minecraft.getInstance().hasSingleplayerServer();
    }

    @Override
    public int guiWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    @Override
    public int guiHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    @Override
    public boolean hudHidden() {
        return GameScreens.hudHidden();
    }

    @Override
    public KeyStroke stroke(Object gameKeyEvent) {
        return GameInput.stroke((KeyEvent) gameKeyEvent);
    }
}
