package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.port.mc.BubbleLayer;
import dev.dryaides.minuit.port.mc.GameTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World tags on the client: the clicks they take, their tick, and their end with the level. One mixin for both
 * loaders; {@code setLevel} runs on join, dimension change and respawn, {@code clearClientLevel} on disconnect. Tags
 * added while no level is live (the title screen) belong to the level entered next.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftWorldTagMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void minuit$tagAttack(CallbackInfoReturnable<Boolean> cir) {
        if (WorldTags.attack()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void minuit$tagContinueAttack(boolean held, CallbackInfo ci) {
        if (WorldTags.continueAttack(held)) {
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void minuit$tagUse(CallbackInfo ci) {
        if (WorldTags.use()) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void minuit$tagTick(CallbackInfo ci) {
        WorldTags.useKey(((Minecraft) (Object) this).options.keyUse.isDown());
        BubbleLayer.tick();
    }

    /** Between two frames: no queued GUI draw can still hold a baked image dropped during the last extraction. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void minuit$closeDroppedTextures(CallbackInfo ci) {
        GameTextures.closeDropped();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void minuit$tagsEndWithLevel(CallbackInfo ci) {
        WorldTags.levelChanged(true);
    }

    @Inject(method = "clearClientLevel", at = @At("HEAD"))
    private void minuit$tagsEndOnDisconnect(Screen next, CallbackInfo ci) {
        WorldTags.levelChanged(false);
    }
}
