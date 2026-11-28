package dev.dryaides.minuit.port.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dryaides.minuit.mixin.client.GuiHighlightAccessor;
import net.minecraft.Util;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.ChatVisiblity;

/** The game calls that moved between Minecraft versions: one copy per port variant. */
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
        Minecraft mc = Minecraft.getInstance();
        Screen back = current();
        mc.setScreen(new ConfirmLinkScreen(open -> {
            if (open) {
                Util.getPlatform().openUri(url);
            }
            mc.setScreen(back);
        }, url, false));
    }

    public static MutableComponent literal(String text) {
        return new TextComponent(text);
    }

    public static MutableComponent translatable(String key) {
        return new TranslatableComponent(key);
    }

    /** The player's field of view setting, in degrees. */
    public static double fov() {
        return Minecraft.getInstance().options.fov;
    }

    /** The HUD options the game reads when it lays out the hotbar, chat and subtitles. */
    public static boolean attackOnHotbar(Options o) {
        return o.attackIndicator == AttackIndicatorStatus.HOTBAR;
    }

    public static boolean chatShown(Options o) {
        return o.chatVisibility != ChatVisiblity.HIDDEN;
    }

    public static double chatScale(Options o) {
        return o.chatScale;
    }

    public static double chatWidth(Options o) {
        return o.chatWidth;
    }

    public static double chatHeight(Options o) {
        return o.chatHeightUnfocused;
    }

    public static boolean subtitles(Options o) {
        return o.showSubtitles;
    }

    /** Hides the game's held item name while the kit's card shows the held item. */
    public static void hideHeldName(Gui gui) {
        ((GuiHighlightAccessor) gui).minuit$toolHighlightTimer(0);
    }
}
