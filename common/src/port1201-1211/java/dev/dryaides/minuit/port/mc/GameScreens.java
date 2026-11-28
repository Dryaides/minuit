package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.effect.MobEffectInstance;

/** The game calls that moved between Minecraft versions, 1.20.1 to 1.21.1; the moved signatures are in {@link GameCalls}. */
public final class GameScreens {

    private GameScreens() {
    }

    public static Screen current() {
        return Minecraft.getInstance().screen;
    }

    public static ToastComponent toasts() {
        return Minecraft.getInstance().getToasts();
    }

    public static InputConstants.Type keyboard() {
        return InputConstants.Type.KEYSYM;
    }

    /** The player answers, then comes back to the open screen. */
    public static void confirmLink(String url) {
        GameCalls.confirmLink(url, current());
    }

    /** The scoreboard objective shown in the sidebar slot, which the game draws on the right. */
    public static boolean sidebarShown(Minecraft client) {
        return client.level != null && GameCalls.sidebarShown(client.level.getScoreboard());
    }

    public static boolean beneficial(MobEffectInstance effect) {
        return GameCalls.beneficial(effect);
    }
}
