package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.client.GameTooltips;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game's tooltip box in the player's theme ({@link GameTooltips}) on 1.19.2 and 1.18.2, Forge and Fabric alike.
 * The first of the box's nine fills is its top edge, which places the box; when the tooltip is themed, all nine are
 * dropped and the frame draws right after the game uploads the batch, before the text. The look ends on every
 * return, a tooltip Forge cancelled included, so later text keeps its own colours.
 */
@Mixin(value = Screen.class, priority = 500)
public abstract class ScreenTooltipMixin {

    @Unique
    private int minuit$fills;
    @Unique
    private List<ClientTooltipComponent> minuit$lines;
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

    @Inject(method = "renderTooltipInternal", at = @At("HEAD"))
    private void minuit$startTip(PoseStack pose, List<ClientTooltipComponent> lines, int x, int y, CallbackInfo ci) {
        this.minuit$fills = 0;
        this.minuit$lines = lines;
        this.minuit$pose = pose;
        this.minuit$look = null;
    }

    @Redirect(method = "renderTooltipInternal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;fillGradient(Lcom/mojang/math/Matrix4f;Lcom/mojang/blaze3d/vertex/BufferBuilder;IIIIIII)V"),
            require = 0)
    private void minuit$boxFill(Matrix4f pose, BufferBuilder buffer, int x0, int y0, int x1, int y1, int z, int from,
                                int to) {
        if (this.minuit$fills++ == 0) {
            // the top edge spans the box 3 wider than the lines on each side, from 4 above them
            this.minuit$x = x0 + 3;
            this.minuit$y = y0 + 4;
            this.minuit$w = x1 - x0 - 6;
            this.minuit$h = minuit$height(this.minuit$lines);
            this.minuit$look = GameTooltips.open(this.minuit$x, this.minuit$y, this.minuit$w, this.minuit$h,
                    from == GameTooltips.GAME_BACKGROUND && to == GameTooltips.GAME_BACKGROUND);
        }
        if (this.minuit$look == null) {
            GuiComponentAccessor.minuit$fillGradient(pose, buffer, x0, y0, x1, y1, z, from, to);
        }
    }

    @Inject(method = "renderTooltipInternal", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;enableTexture()V", ordinal = 0, shift = At.Shift.AFTER))
    private void minuit$themedBox(CallbackInfo ci) {
        if (this.minuit$look != null) {
            GameTooltips.frame(this.minuit$pose, this.minuit$look, this.minuit$x, this.minuit$y, this.minuit$w,
                    this.minuit$h, GameTooltips.DEPTH);
        }
    }

    @Inject(method = "renderTooltipInternal", at = @At("RETURN"))
    private void minuit$endTip(CallbackInfo ci) {
        ItemTipLook.end();
        this.minuit$lines = null;
        this.minuit$pose = null;
        this.minuit$look = null;
    }

    /** The height of tooltip lines, as the game measures them for its box: a lone line drops its 2 pixels of gap. */
    @Unique
    private static int minuit$height(List<ClientTooltipComponent> lines) {
        int h = lines.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent line : lines) {
            h += line.getHeight();
        }
        return h;
    }
}
