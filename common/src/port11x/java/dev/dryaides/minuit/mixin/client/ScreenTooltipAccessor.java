package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's tooltip drawing for a list of parts minuit built itself. */
@Mixin(Screen.class)
public interface ScreenTooltipAccessor {

    @Invoker("renderTooltipInternal")
    void minuit$renderTooltip(PoseStack pose, List<ClientTooltipComponent> parts, int x, int y);
}
