package dev.dryaides.minuit.internal;

public final class UiScale {

    public static final ClientKey<Integer> KEY = ClientKey.number("uiScale", 0, Integer.MIN_VALUE, Integer.MAX_VALUE);

    /**
     * The stored steps that mean Auto: the scale comes from the window, not from the game's GUI Scale. Far past
     * any step the picker offers, so an old config's number never reads as Auto. Public as
     * {@code MinuitClient.UI_SCALE_AUTO}.
     */
    public static final int AUTO = 1000;

    /** Auto picks the largest scale that still leaves this many GUI pixels: the settings window then fits at 616 by 336. */
    static final int AUTO_MIN_W = 640;
    static final int AUTO_MIN_H = 360;

    public static final int STEPS = 3;

    private UiScale() {
    }

    /** The largest GUI scale a framebuffer holds, by the game's rule for "Auto": 320 by 240 GUI pixels at least. */
    public static int maxScale(int framebufferW, int framebufferH) {
        return Math.max(1, Math.min(framebufferW / 320, framebufferH / 240));
    }

    static int auto(int framebufferW, int framebufferH) {
        return Math.max(1, Math.min(framebufferW / AUTO_MIN_W, framebufferH / AUTO_MIN_H));
    }

    public static int effective(int gameGuiScale, int steps, int guiWidth, int guiHeight) {
        return effective(gameGuiScale, steps, guiWidth, guiHeight,
                HostState.framebufferWidth(), HostState.framebufferHeight());
    }

    public static int effective(int gameGuiScale, int steps, int guiWidth, int guiHeight, int framebufferW,
                                int framebufferH) {
        if (gameGuiScale <= 0) {
            return gameGuiScale;
        }
        int w = matches(guiWidth, gameGuiScale, framebufferW) ? framebufferW : guiWidth * gameGuiScale;
        int h = matches(guiHeight, gameGuiScale, framebufferH) ? framebufferH : guiHeight * gameGuiScale;
        int max = Math.max(gameGuiScale, maxScale(w, h));
        if (steps == AUTO) {
            return Math.max(Math.max(1, gameGuiScale - STEPS), Math.min(Math.min(max, gameGuiScale + STEPS), auto(w, h)));
        }
        return Math.max(1, Math.min(max, gameGuiScale + steps));
    }

    private static boolean matches(int gui, int gameGuiScale, int framebuffer) {
        int over = gui * gameGuiScale - framebuffer;
        return framebuffer > 0 && over >= 0 && over < gameGuiScale;
    }

    public static float factor(int gameGuiScale, int steps, int guiWidth, int guiHeight) {
        return gameGuiScale <= 0 ? 1F : effective(gameGuiScale, steps, guiWidth, guiHeight) / (float) gameGuiScale;
    }
}
