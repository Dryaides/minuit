package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.GuiDraw;
import dev.dryaides.minuit.internal.MenuLook;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The modpack's logo, or none, in place of the game's ({@link MenuLook#logo}), and no splash when the pack hides it
 * ({@link MenuLook#hideSplash}), on 1.16.5 to 1.19.2: the title screen draws both itself there, the logo in two
 * outlined halves plus the edition strip, the splash only while its text is set.
 */
@Mixin(value = TitleScreen.class, priority = 500)
public abstract class TitleScreenLogoMixin {

    @Shadow
    @Final
    private boolean fading;

    @Shadow
    private long fadeInStart;

    @Unique
    private PoseStack minuit$pose;

    /** 0 not asked this frame, 1 the game's logo, 2 the pack's drawn or hidden. */
    @Unique
    private int minuit$logo;

    @Inject(method = "render", at = @At("HEAD"))
    private void minuit$frame(PoseStack pose, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        this.minuit$pose = pose;
        this.minuit$logo = 0;
    }

    @Unique
    private boolean minuit$packLogo() {
        if (this.minuit$logo == 0) {
            float alpha = this.fading ? Mth.clamp((Util.getMillis() - this.fadeInStart) / 1000F - 1F, 0F, 1F) : 1F;
            int width = ((Screen) (Object) this).width;
            this.minuit$logo = MenuLook.logo(new GuiDraw(this.minuit$pose), width, alpha) ? 2 : 1;
        }
        return this.minuit$logo == 2;
    }

    @Redirect(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/TitleScreen;blitOutlineBlack(IILjava/util/function/BiConsumer;)V"))
    private void minuit$logoHalf(TitleScreen self, int w, int h, BiConsumer<Integer, Integer> blit) {
        if (!minuit$packLogo()) {
            self.blitOutlineBlack(w, h, blit);
        }
    }

    @Redirect(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/TitleScreen;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIFFIIII)V"))
    private void minuit$edition(PoseStack pose, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        if (!minuit$packLogo()) {
            GuiComponent.blit(pose, x, y, u, v, w, h, texW, texH);
        }
    }

    @Redirect(method = "render", require = 0, at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/gui/screens/TitleScreen;splash:Ljava/lang/String;"))
    private String minuit$splash(TitleScreen self) {
        return MenuLook.hideSplash() ? null : this.splash;
    }

    @Shadow
    private String splash;
}
