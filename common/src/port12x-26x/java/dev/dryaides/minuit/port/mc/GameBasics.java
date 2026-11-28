package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.Words;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

import java.nio.file.Path;

/** The 1.20.1 to 26.x calls {@link Bridges} needs. */
final class GameBasics {

    private GameBasics() {
    }

    static Path gameDir() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }

    static Words words() {
        return I18n::get;
    }

    /** The player's field of view setting, in degrees. */
    static double fov() {
        return Minecraft.getInstance().options.fov().get();
    }
}
