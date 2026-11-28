package dev.dryaides.minuit.internal;

public final class OtherMenuMods {

    /** FancyMenu's main class (FancyMenu 3.x; not checked against a running copy). */
    static final String FANCY_MENU = "de.keksuccino.fancymenu.FancyMenu";

    private static volatile Boolean fancyMenu;

    private OtherMenuMods() {
    }

    public static boolean ownScreen(String kind) {
        return (MenuLook.TITLE.equals(kind) || MenuLook.PAUSE.equals(kind)) && fancyMenu();
    }

    static boolean fancyMenu() {
        Boolean known = fancyMenu;
        if (known == null) {
            known = present(FANCY_MENU);
            fancyMenu = known;
            if (known) {
                System.getLogger("minuit").log(System.Logger.Level.INFO,
                        "FancyMenu found: the modpack's menu look leaves its title and pause screens to it");
            }
        }
        return known;
    }

    private static boolean present(String className) {
        try {
            Class.forName(className, false, OtherMenuMods.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
