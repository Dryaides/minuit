package dev.dryaides.minuit.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import dev.dryaides.minuit.internal.BedrockHotbar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Bedrock hotbar on the bars over the hotbar (experience, jump, locator) and the experience level:
 * {@code ContextualBarRenderer} on 26.1.2, {@code ContextualBar} from 26.2 on, the same interface renamed (javap).
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.contextualbar.ContextualBarRenderer",
        "net.minecraft.client.gui.contextualbar.ContextualBar"})
public interface ContextualBarBedrockHotbarMixin {
    @WrapOperation(method = "top", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledHeight()I"), require = 0)
    default int minuit$bedrockBarTop(Window window, Operation<Integer> height) {
        return BedrockHotbar.bottom(height.call(window));
    }

    @WrapOperation(method = "extractExperienceLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;guiHeight()I"), require = 0)
    private static int minuit$bedrockLevel(GuiGraphicsExtractor graphics, Operation<Integer> height) {
        return BedrockHotbar.bottom(height.call(graphics));
    }
}
