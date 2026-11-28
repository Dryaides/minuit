package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.client.MinuitClient;

public final class BedrockHotbar {
    public static final ClientKey<Boolean> KEY = ClientKey.flag("bedrockHotbar", false, false)
            .askedAs(dev.dryaides.minuit.Feature.BEDROCK_HOTBAR, true);
    /** Gap under the bar, in GUI pixels, measured on Bedrock's own HUD (refs/mod_ui_refs). */
    public static final int LIFT = 6;
    public static final int BAR_WIDTH = 182;
    public static final int SELECTION = 24;
    public static final int SLOT_STEP = 20;

    private BedrockHotbar() {
    }

    private static volatile boolean served;

    public static void serve() {
        served = true;
    }

    public static boolean served() {
        return served;
    }

    public static boolean on() {
        return MinuitClient.bedrockHotbar();
    }

    public static int bottom(int guiHeight) {
        return bottom(guiHeight, on());
    }

    public static int bottom(int guiHeight, boolean on) {
        return on ? guiHeight - LIFT : guiHeight;
    }

    public static int selectionX(int guiWidth, int slot) {
        return guiWidth / 2 - BAR_WIDTH / 2 - 1 + slot * SLOT_STEP;
    }

    /**
     * Row of the selection frame the game leaves out: it draws the frame's first 23 rows from one row above the bar,
     * so the 24th falls on the bar's bottom edge. The frame is symmetric top to bottom, so its first row serves.
     */
    public static int missingRowY(int guiHeight) {
        return bottom(guiHeight, true);
    }
}
