package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.MenuLook;
import dev.dryaides.minuit.port.mc.MenuScreens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The modpack's menu look ({@link MenuLook}) on the game's own screens, through the background method every screen
 * shares (the in-world dim or the dirt tile), and its decor after the screen. 1.20.4: the title screen draws its panorama through PanoramaRenderer
 * with no shared screen method, so it keeps the panorama here.
 */
@Mixin(Screen.class)
public abstract class MenuLookScreenMixin {

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void minuit$menuBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        String kind = MenuLook.on() ? MenuScreens.kind(this) : null;
        if (kind != null && MenuLook.background(new GuiDraw(graphics), kind, this.width, this.height,
                () -> MenuScreens.widgets((Screen) (Object) this))) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void minuit$menuDecor(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        String kind = MenuLook.on() ? MenuScreens.kind(this) : null;
        if (kind != null) {
            MenuLook.over(new GuiDraw(graphics), kind, this.width, this.height, () -> MenuScreens.widgets((Screen) (Object) this));
        }
    }
}
