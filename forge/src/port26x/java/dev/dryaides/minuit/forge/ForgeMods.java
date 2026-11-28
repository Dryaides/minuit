package dev.dryaides.minuit.forge;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

/** The mod list and the logout event on Forge 26.x (EventBus 7, static ModList). */
final class ForgeMods {

    private ForgeMods() {
    }

    static IModFileInfo fileById(String modId) {
        return ModList.getModFileById(modId);
    }

    static List<IModFileInfo> files() {
        return ModList.getModFiles();
    }

    static void onLogout(Consumer<Player> left) {
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(event -> left.accept(event.getEntity()));
    }
}
