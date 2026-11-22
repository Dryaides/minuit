package dev.dryaides.minuit.internal;

import java.util.function.Consumer;

/**
 * The game's log for lines core writes itself. A port whose game does not ship slf4j (1.12.2 runs log4j2 on
 * Java 8) hands its logger to {@link #to}; without one the line goes to slf4j where it exists, else to
 * System.Logger, as in the bench. Not API.
 */
public final class GameLog {

    private static volatile Consumer<String> sink;

    private GameLog() {
    }

    /** Where {@link #info} writes from now on; a port calls it once, with its own logger. */
    public static void to(Consumer<String> to) {
        sink = to;
    }

    public static void info(String line) {
        Consumer<String> to = sink;
        if (to != null) {
            to.accept(line);
            return;
        }
        try {
            org.slf4j.LoggerFactory.getLogger("minuit").info(line);
        } catch (NoClassDefFoundError absent) {
            System.getLogger("minuit").log(System.Logger.Level.INFO, line);
        }
    }
}
