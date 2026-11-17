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
 * level change that drops them. A closed connection leaves {@code level} null, which the tick turns into the drop.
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

    @Inject(method = "tick", at = @At("TAIL"))
    private void minuit$tagTick(CallbackInfo ci) {
        GameWorldView.tick();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void minuit$tagLevel(ClientLevel level, CallbackInfo ci) {
        WorldTags.levelChanged();
    }
}
