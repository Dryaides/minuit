package dev.dryaides.minuit.internal.formui;

/**
 * Which form screen is up, for the game's form screen: the server may close a form while the theme
 * page is over it, and a screen that goes without the player closing it marks the form replaced.
 * Not API.
 */
public final class FormScreenState {

    private static FormScreenState up;

    private final FormPanel form;
    private boolean byPlayer;
    private boolean over;

    public FormScreenState(FormPanel form) {
        this.form = form;
    }

    public FormPanel form() {
        return this.form;
    }

    public static boolean close(FormPanel form, boolean away) {
        if (up == null || up.form != form) {
            return false;
        }
        if (away) {
            up.over = true;
            return false;
        }
        return true;
    }

    public boolean built() {
        up = this;
        return this.over;
    }

    public void closedByPlayer() {
        this.byPlayer = true;
    }

    public boolean removed(FormClient client) {
        if (up == this) {
            up = null;
        }
        if (!this.byPlayer && client.shown() == this.form) {
            client.replaced();
            return true;
        }
        return false;
    }
}
