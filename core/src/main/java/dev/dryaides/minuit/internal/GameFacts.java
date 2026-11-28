package dev.dryaides.minuit.internal;

public final class GameFacts {

    private static volatile String game = "unknown";
    private static volatile String loader = "unknown";

    private GameFacts() {
    }

    public static void record(String gameVersion, String loaderNameAndVersion) {
        if (gameVersion != null && !gameVersion.isBlank()) {
            game = gameVersion;
        }
        if (loaderNameAndVersion != null && !loaderNameAndVersion.isBlank()) {
            loader = loaderNameAndVersion;
        }
    }

    public static String game() {
        return game;
    }

    public static String loader() {
        return loader;
    }
}
