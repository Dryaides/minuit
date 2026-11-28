package dev.dryaides.minuit.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.dryaides.minuit.internal.BedrockHotbar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Bedrock hotbar on the game's HUD class: {@code Gui} on 26.1.2, {@code Hud} from 26.2 on (same methods, checked
 * with javap on both). Named by string with {@link Pseudo} so the one absent on a version is skipped; every injector
 * is optional because NeoForge splits the player's bars into its own methods.
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"})
public abstract class HudBedrockHotbarMixin {
    @Unique
    private static final Identifier MINUIT$SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");

    @ModifyExpressionValue(method = {"extractItemHotbar", "extractPlayerHealth", "extractVehicleHealth", "extractSelectedItemName",
            "extractOverlayMessage", "extractHealthLevel", "extractArmorLevel", "extractFoodLevel", "extractAirLevel"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;guiHeight()I"),
            require = 0)
    private int minuit$bedrockBottom(int guiHeight) {
        return BedrockHotbar.bottom(guiHeight);
    }

    @Inject(method = "extractItemHotbar", at = @At("TAIL"), require = 0)
    private void minuit$bedrockSelectionRow(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (!BedrockHotbar.on() || !(Minecraft.getInstance().getCameraEntity() instanceof Player player)) {
            return;
        }
        int x = BedrockHotbar.selectionX(graphics.guiWidth(), player.getInventory().getSelectedSlot());
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MINUIT$SELECTION, BedrockHotbar.SELECTION,
                BedrockHotbar.SELECTION - 1, 0, 0, x, BedrockHotbar.missingRowY(graphics.guiHeight()),
                BedrockHotbar.SELECTION, 1);
    }
}
