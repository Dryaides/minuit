package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.port.mc.GameWorldView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World tags on the client: the three clicks a hovered tag takes, the tick that ages and occludes tags, and the
 * level they belong to: {@code setLevel} (join, dimension, respawn) enters a level, {@code GameWorldView.tick} sees
 * the level go on disconnect.
 */
@Mixin(Minecraft.class)
public abstract class WorldTagInputMixin {

    // startAttack returns boolean from 1.18.2 and void on 1.18.1 (SRG m_91276_), and the 1.18.2 jar also loads on
    // 1.18.1: each form is optional, so the one the running game has applies.
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void minuit$tagAttack(CallbackInfoReturnable<Boolean> cir) {
        if (WorldTags.attack()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "m_91276_()V", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void minuit$tagAttack1181(CallbackInfo ci) {
        if (WorldTags.attack()) {
            ci.cancel();
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void minuit$tagContinue(boolean held, CallbackInfo ci) {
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
        GameWorldView.tick();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void minuit$tagLevel(ClientLevel level, CallbackInfo ci) {
        WorldTags.levelChanged(true);
    }
}
