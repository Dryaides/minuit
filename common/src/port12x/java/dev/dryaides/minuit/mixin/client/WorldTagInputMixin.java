package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.port.mc.GameWorldView;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World tags on the client: the three clicks a hovered tag takes, the tick that ages and occludes tags, and the
 * level they belong to: {@code setLevel} (join, dimension, respawn) enters a level, {@code GameWorldView.tick} sees
 * the level go on disconnect. {@code setLevel} takes one argument on 1.20.1 and two on 1.21.1, so it is named alone.
 */
@Mixin(Minecraft.class)
public abstract class WorldTagInputMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void minuit$tagAttack(CallbackInfoReturnable<Boolean> cir) {
        if (WorldTags.attack()) {
            cir.setReturnValue(false);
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

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void minuit$tagsEnterLevel(CallbackInfo ci) {
        WorldTags.levelChanged(true);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void minuit$tagTick(CallbackInfo ci) {
        WorldTags.useKey(((Minecraft) (Object) this).options.keyUse.isDown());
        GameWorldView.tick();
    }
}
