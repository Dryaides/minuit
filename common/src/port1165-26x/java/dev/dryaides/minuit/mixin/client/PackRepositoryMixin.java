package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.port.mc.WholeGameSource;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Adds the whole-game pack's source to the game's client pack list (the one built with the game's own
 * {@link ClientPackSource}), on every loader: the list's sources are fixed once built, and the game builds it before
 * mods start. Server and world data pack lists are left alone. Up to 1.19.2 one constructor delegates to the other,
 * so the source is added once.
 */
@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {

    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void minuit$wholeGame(CallbackInfo ci) {
        boolean client = false;
        for (RepositorySource source : this.sources) {
            if (source instanceof WholeGameSource) {
                return;
            }
            client |= source instanceof ClientPackSource;
        }
        if (client) {
            Set<RepositorySource> more = new LinkedHashSet<>(this.sources);
            more.add(new WholeGameSource());
            this.sources = more;
        }
    }
}
