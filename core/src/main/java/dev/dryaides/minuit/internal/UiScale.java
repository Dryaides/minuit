package dev.dryaides.minuit.internal;

/** The maths of the player's UI scale: whole GUI scale steps around the game's own GUI Scale. */
public final class UiScale {

    private UiScale() {
    }

    /** The largest GUI scale a framebuffer holds, by the game's rule for "Auto": 320 by 240 GUI pixels at least. */
    public static int maxScale(int framebufferW, int framebufferH) {
        return Math.max(1, Math.min(framebufferW / 320, framebufferH / 240));
    }

    /**
     * The GUI scale minuit draws at: {@code gameGuiScale + steps} between 1 and the window's largest scale. The
     * framebuffer is {@code guiWidth * gameGuiScale} by {@code guiHeight * gameGuiScale}. An unknown game scale
     * ({@code <= 0}) is returned unchanged.
     */
    public static int effective(int gameGuiScale, int steps, int guiWidth, int guiHeight) {
        if (gameGuiScale <= 0) {
            return gameGuiScale;
        }
        int max = Math.max(gameGuiScale, maxScale(guiWidth * gameGuiScale, guiHeight * gameGuiScale));
        return Math.max(1, Math.min(max, gameGuiScale + steps));
    }

    /** What the kit pushes: {@link #effective} over the game's GUI scale; 1 when the game scale is unknown. */
    public static float factor(int gameGuiScale, int steps, int guiWidth, int guiHeight) {
        return gameGuiScale <= 0 ? 1F : effective(gameGuiScale, steps, guiWidth, guiHeight) / (float) gameGuiScale;
    }
}
