package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.MenuLook;
import dev.dryaides.minuit.port.mc.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The modpack's menu look ({@link MenuLook}) on 1.16.5 to 1.19.2: the pause and menu backgrounds through the
 * {@code renderBackground} the one-argument form delegates to, and the decor once the screen drew its widgets. The
 * title screen draws its panorama and logo itself on these versions, so it keeps them; its decor still applies.
 */
@Mixin(Screen.class)
public abstract class MenuLookScreenMixin {

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(method = "renderBackground(Lcom/mojang/blaze3d/vertex/PoseStack;I)V", at = @At("HEAD"), cancellable = true)
    private void minuit$menuBackground(PoseStack pose, int offset, CallbackInfo ci) {
        String kind = MenuLook.on() ? MenuScreens.kind(this) : null;
        if (kind != null && MenuLook.background(new GuiDraw(pose), kind, this.width, this.height,
                () -> MenuScreens.widgets((Screen) (Object) this))) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void minuit$menuDecor(PoseStack pose, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        String kind = MenuLook.on() ? MenuScreens.kind(this) : null;
        if (kind != null) {
            MenuLook.over(new GuiDraw(pose), kind, this.width, this.height,
                    () -> MenuScreens.widgets((Screen) (Object) this));
        }
    }
}
