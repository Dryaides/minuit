package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.client.MinuitClient;

/**
 * Where the game's hotbar sits when the player picks the Bedrock layout ({@code bedrockHotbar} in the client config).
 * Bedrock Edition draws the 22 px bar {@link #LIFT} px above the screen's bottom edge and frames the held slot with
 * the whole 24 px selection, one row past the bar above and below; Java Edition puts the bar on the edge and cuts the
 * selection's last row. The loader side reads the screen height through {@link #bottom} wherever the game places the
 * hotbar, the hearts, food, armour and air rows, the mount's health, the experience, jump and locator bars, the held
 * item's name and the action bar message, so all of them move together. Not API.
 */
public final class BedrockHotbar {
    /** Gap under the bar, in GUI pixels, measured on Bedrock's own HUD (refs/mod_ui_refs). */
    public static final int LIFT = 6;
    /** The game's hotbar, selection frame and slot step, in GUI pixels. */
    public static final int BAR_WIDTH = 182;
    public static final int SELECTION = 24;
    public static final int SLOT_STEP = 20;

    private BedrockHotbar() {
    }

    private static volatile boolean served;

    /** Called at client start by a port whose mixins draw the lowered hotbar; the theme page then shows the row. */
    public static void serve() {
        served = true;
    }

    public static boolean served() {
        return served;
    }

    public static boolean on() {
        return MinuitClient.bedrockHotbar();
    }

    /** The bottom edge the HUD lays itself out from: the screen's own, or {@link #LIFT} px higher. */
    public static int bottom(int guiHeight) {
        return bottom(guiHeight, on());
    }

    public static int bottom(int guiHeight, boolean on) {
        return on ? guiHeight - LIFT : guiHeight;
    }

    /** Left edge of the selection frame over hotbar slot {@code slot} (0 to 8). */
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
