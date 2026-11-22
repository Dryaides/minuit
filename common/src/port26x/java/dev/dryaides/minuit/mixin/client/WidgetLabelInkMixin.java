package dev.dryaides.minuit.mixin.client;

import dev.dryaides.minuit.internal.WholeGame;
import dev.dryaides.minuit.port.mc.LabelInk;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The game's text collector writing a widget's label in the ink {@link WidgetLabelMixin} set on it. */
@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor$RenderingTextCollector")
public abstract class WidgetLabelInkMixin implements LabelInk {

    @Unique
    private int minuit$ink;

    @Override
    public void minuit$ink(int argb) {
        this.minuit$ink = argb;
    }

    @ModifyArg(method = "accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V",
            require = 0, index = 5, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/GuiTextRenderState;<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;Lorg/joml/Matrix3x2fc;IIIIZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V"))
    private int minuit$applyInk(Font font, FormattedCharSequence text, Matrix3x2fc pose, int x, int y, int color,
            int background, boolean shadow, boolean outline, ScreenRectangle scissor) {
        int ink = this.minuit$ink;
        return ink == 0 ? color : color & 0xFF000000 | ink & 0xFFFFFF;
    }

    @ModifyArg(method = "accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V",
            require = 0, index = 7, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/state/gui/GuiTextRenderState;<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;Lorg/joml/Matrix3x2fc;IIIIZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V"))
    private boolean minuit$inkShadow(boolean shadow) {
        int ink = this.minuit$ink;
        return ink == 0 ? shadow : WholeGame.labelShadow(ink, shadow);
    }
}
