package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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
        return InputConstants.Type.KEYSYM;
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

    /** An advancement's title: DisplayInfo is a record from 26.3 ({@code title()}), a class before. */
    public static Component advancementTitle(DisplayInfo display) {
        return display.getTitle();
    }

    /** An advancement's frame: {@code type()} from 26.3, {@code getType()} before. */
    public static AdvancementType advancementType(DisplayInfo display) {
        return display.getType();
    }

    /** An entity for a preview, never added to the level; from 26.2 a monster in a peaceful world needs its checks skipped. */
    public static net.minecraft.world.entity.Entity previewEntity(net.minecraft.world.entity.EntityType<?> type, net.minecraft.world.level.Level level) {
        return type.create(level, new net.minecraft.world.entity.EntitySpawnRequest(net.minecraft.world.entity.EntitySpawnReason.LOAD, true));
    }
}
