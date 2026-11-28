package dev.dryaides.minuit.port.mc;

import dev.dryaides.minuit.mixin.client.GameRendererInvoker;
import dev.dryaides.minuit.mixin.client.GuiGraphicsStateAccessor;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.world.item.ItemStack;

/**
 * What the shared 12111-26x code reads from the game in a way each version reaches differently. 1.21.11: through
 * accessors (Fabric 1.21.11 is obfuscated, so no reflection by name), the FOV from the game renderer.
 */
public final class GameAccess {
    private GameAccess() {
    }

    public static GuiRenderState guiState(GuiGraphics g) {
        return ((GuiGraphicsStateAccessor) g).minuit$state();
    }

    public static ScreenRectangle scissor(GuiGraphics g) {
        return ((GuiGraphicsStateAccessor) g).minuit$textParameters(1.0F).scissor();
    }

    public static float fov(Camera camera, float partialTick) {
        return ((GameRendererInvoker) Minecraft.getInstance().gameRenderer).minuit$fov(camera, partialTick, true);
    }

    public static ItemStack advancementIcon(Object toast, DisplayInfo display) {
        return display.getIcon();
    }
}
