package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.client.GameTooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * The game's tooltip box and lines in the player's theme on 1.16.5 ({@link GameTooltips}). The game draws them in
 * {@code renderTooltip} on Fabric and in the {@code renderToolTip} Forge splits out of it; item tooltips on Forge go
 * through Forge's own drawing and its events instead. The fills are dropped and the frame drawn once the batch is
 * uploaded, then each line takes the look's ink.
 */
@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenTooltipMixin {

    private static final String FABRIC = "renderTooltip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;II)V";
    private static final String FORGE = "renderToolTip(Lcom/mojang/blaze3d/vertex/PoseStack;Ljava/util/List;IILnet/minecraft/client/gui/Font;)V";

    @Unique
    private int minuit$fills;
    @Unique
    private int minuit$count;
    @Unique
    private PoseStack minuit$pose;
    @Unique
    private ItemTipLook minuit$look;
    @Unique
    private int minuit$x;
    @Unique
    private int minuit$y;
    @Unique
    private int minuit$w;
    @Unique
    private int minuit$h;

    @Inject(method = FABRIC, at = @At("HEAD"), require = 0)
    private void minuit$startFabric(PoseStack pose, List<? extends FormattedCharSequence> lines, int x, int y,
                                    CallbackInfo ci) {
        minuit$start(pose, lines.size());
    }

    @Inject(method = FORGE, at = @At("HEAD"), require = 0)
    private void minuit$startForge(PoseStack pose, List<? extends FormattedCharSequence> lines, int x, int y,
                                   Font font, CallbackInfo ci) {
        minuit$start(pose, lines.size());
    }

    @Unique
    private void minuit$start(PoseStack pose, int count) {
        this.minuit$fills = 0;
        this.minuit$count = count;
        this.minuit$pose = pose;
        this.minuit$look = null;
    }

    @Redirect(method = {FABRIC, FORGE}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;fillGradient(Lcom/mojang/math/Matrix4f;Lcom/mojang/blaze3d/vertex/BufferBuilder;IIIIIII)V"),
            require = 0)
    private void minuit$boxFill(Matrix4f pose, BufferBuilder buffer, int x0, int y0, int x1, int y1, int z, int from,
                                int to) {
        if (this.minuit$fills++ == 0) {
            // the top edge spans the box 3 wider than the lines on each side, from 4 above them; a lone line is
            // 8 high, each more adds 10 and the first gap 2
            this.minuit$x = x0 + 3;
            this.minuit$y = y0 + 4;
            this.minuit$w = x1 - x0 - 6;
            this.minuit$h = this.minuit$count <= 1 ? 8 : 10 + (this.minuit$count - 1) * 10;
            this.minuit$look = GameTooltips.open(this.minuit$x, this.minuit$y, this.minuit$w, this.minuit$h,
                    from == GameTooltips.GAME_BACKGROUND && to == GameTooltips.GAME_BACKGROUND);
        }
        if (this.minuit$look == null) {
            GuiComponentBatchInvoker.minuit$fillGradient(pose, buffer, x0, y0, x1, y1, z, from, to);
        }
    }

    @Inject(method = {FABRIC, FORGE}, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;enableTexture()V", ordinal = 0, shift = At.Shift.AFTER),
            require = 0)
    private void minuit$themedBox(CallbackInfo ci) {
        if (this.minuit$look != null && this.minuit$pose != null) {
            GameTooltips.frame(this.minuit$pose, this.minuit$look, this.minuit$x, this.minuit$y, this.minuit$w,
                    this.minuit$h, GameTooltips.DEPTH);
        }
    }

    @Redirect(method = {FABRIC, FORGE}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLcom/mojang/math/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;ZII)I"),
            require = 0)
    private int minuit$themedInk(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow,
                                 Matrix4f pose, MultiBufferSource buffers, boolean seeThrough, int background,
                                 int light) {
        ItemTipLook look = this.minuit$look;
        if (look == null) {
            return font.drawInBatch(text, x, y, color, shadow, pose, buffers, seeThrough, background, light);
        }
        return font.drawInBatch(minuit$legible(text, look), x, y, look.nextInk() | 0xFF000000, false, pose, buffers,
                seeThrough, background, light);
    }

    @Inject(method = {FABRIC, FORGE}, at = @At("RETURN"), require = 0)
    private void minuit$endTip(CallbackInfo ci) {
        if (this.minuit$look != null) {
            ItemTipLook.end();
        }
        this.minuit$pose = null;
        this.minuit$look = null;
    }

    @Unique
    private static FormattedCharSequence minuit$legible(FormattedCharSequence text, ItemTipLook look) {
        return sink -> text.accept((index, style, codepoint) -> {
            TextColor color = style.getColor();
            return sink.accept(index, color == null ? style
                    : style.withColor(TextColor.fromRgb(look.inkOf(color.getValue()) & 0xFFFFFF)), codepoint);
        });
    }
}
