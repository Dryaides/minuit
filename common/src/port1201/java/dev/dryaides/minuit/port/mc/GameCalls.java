package dev.dryaides.minuit.port.mc;

import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.scores.Scoreboard;

/** {@link GameScreens}' calls whose signatures moved, 1.20.1. */
final class GameCalls {

    private GameCalls() {
    }

    static void confirmLink(String url, Screen screen) {
        ConfirmLinkScreen.confirmLinkNow(url, screen, false);
    }

    static boolean sidebarShown(Scoreboard board) {
        return board.getDisplayObjective(1) != null;
    }

    static boolean beneficial(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial();
    }
}
