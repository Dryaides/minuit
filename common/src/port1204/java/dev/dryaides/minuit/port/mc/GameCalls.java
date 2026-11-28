package dev.dryaides.minuit.port.mc;

import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.DisplaySlot;

/** {@link GameScreens}' calls whose signatures moved, 1.20.4. */
final class GameCalls {

    private GameCalls() {
    }

    static void confirmLink(String url, Screen screen) {
        ConfirmLinkScreen.confirmLinkNow(screen, url);
    }

    static boolean sidebarShown(Scoreboard board) {
        return board.getDisplayObjective(DisplaySlot.SIDEBAR) != null;
    }

    static boolean beneficial(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial();
    }
}
