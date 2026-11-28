package dev.dryaides.minuit.internal.port;

public interface ScreenBridge {

    ScreenBridge NONE = new ScreenBridge() {
    };

    default void openThemePage(Object parent, String themeId) {
    }

    default void openHudEditor(String modId) {
    }

    default void onGameThread(Runnable task) {
        task.run();
    }

    default void close() {
    }

    default boolean singleplayer() {
        return false;
    }

    default int guiWidth() {
        return 0;
    }

    default int guiHeight() {
        return 0;
    }

    default boolean hudHidden() {
        return false;
    }

    default KeyStroke stroke(Object gameKeyEvent) {
        return (KeyStroke) gameKeyEvent;
    }
}
