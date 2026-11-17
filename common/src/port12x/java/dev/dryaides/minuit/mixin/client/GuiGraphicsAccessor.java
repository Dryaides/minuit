package dev.dryaides.minuit.mixin.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Whether {@code GuiGraphics} holds its fills for one flush ({@code drawManaged}), so the themed tooltip box can draw
 * unheld; and the game's tooltip drawing for a list of parts minuit built itself.
 */
@Mixin(GuiGraphics.class)
public interface GuiGraphicsAccessor {

    @Accessor("managed")
    boolean minuit$managed();

    @Accessor("managed")
    void minuit$managed(boolean managed);

    @Invoker("renderTooltipInternal")
    void minuit$renderTooltip(Font font, List<ClientTooltipComponent> parts, int x, int y,
                              ClientTooltipPositioner positioner);
}
