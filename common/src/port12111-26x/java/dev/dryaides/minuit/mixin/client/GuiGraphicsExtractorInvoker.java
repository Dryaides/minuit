package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

/** Queues a list of tooltip parts minuit built itself, as the game queues its own (26.1.2 to 26.3 alike). */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorInvoker {

    @Invoker("setTooltipForNextFrameInternal")
    void minuit$queueTooltip(Font font, List<ClientTooltipComponent> lines, int x, int y,
                             ClientTooltipPositioner positioner, Identifier style, boolean replaceExisting);
}
