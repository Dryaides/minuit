package dev.dryaides.minuit.internal;

/**
 * How a toast minuit draws leaves, the player's choice for the whole game. {@link #SLIDE}: the game's way, the card
 * stays opaque while the game's stack slides it out. {@link #FADE}: the card fades out over its last 300 ms, before
 * the slide. Toasts minuit does not draw (the game's own look) always leave the game's way.
 */
public enum ToastLeave {
    SLIDE,
    FADE;

    public static final ClientKey<ToastLeave> KEY = ClientKey.named("toastLeave", FADE, true, ToastLeave::parse);

    public static ToastLeave parse(String name) {
        if (name != null) {
            for (ToastLeave m : values()) {
                if (m.name().equalsIgnoreCase(name)) {
                    return m;
                }
            }
        }
        return null;
    }
}
