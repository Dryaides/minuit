package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;

/** The game calls that moved between Minecraft versions: one copy per port variant. */
public final class GameScreens {

    private GameScreens() {
    }

    public static Screen current() {
        return Minecraft.getInstance().gui.screen();
    }

    public static ToastManager toasts() {
        return Minecraft.getInstance().gui.toastManager();
    }

    public static InputConstants.Type keyboard() {
        return InputConstants.Type.KEYBOARD;
    }

    /** F1: the game draws no HUD. */
    public static boolean hudHidden() {
        return Minecraft.getInstance().gui.hud.isHidden();
    }

    /**
     * Opens {@code screen}, or closes the current one for null. Not {@code setScreenAndShow}: its forced frame
     * skips the world, so the new screen flashes over black for one frame.
     */
    public static void show(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    public static BossHealthOverlay bossOverlay() {
        return Minecraft.getInstance().gui.hud.getBossOverlay();
    }

    public static void extractDeferredSubtitles() {
        Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
    }

    /** The camera the game renders this frame with; GameRenderer names it getMainCamera before 26.2, mainCamera after. */
    public static Camera camera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }
}
