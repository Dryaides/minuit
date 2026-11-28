package dev.dryaides.minuit.forge;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;

/** The mod list and the logout event on Forge 1.21.1 (EventBus 6, ModList instance). */
final class ForgeMods {

    private ForgeMods() {
    }

    static IModFileInfo fileById(String modId) {
        return ModList.get().getModFileById(modId);
    }

    static List<IModFileInfo> files() {
        return ModList.get().getModFiles();
    }

    static void onLogout(Consumer<Player> left) {
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> left.accept(event.getEntity()));
    }
}
