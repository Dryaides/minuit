package dev.dryaides.minuit.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.client.TipPipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;

/** Forge's gather event for item lines, and the stack kept for its tooltip events, on 1.19.2 and 1.18.2. */
final class ForgeTips implements TipPipe.Loader {

    @Override
    public List<ClientTooltipComponent> gather(ItemStack stack, List<Component> lines, Optional<TooltipComponent> image,
                                               int mx, int screenW, int screenH, Font font) {
        return ForgeHooksClient.gatherTooltipComponents(stack, lines, image, mx, screenW, screenH, null, font);
    }

    @Override
    public void item(Screen screen, PoseStack pose, List<Component> lines, Optional<TooltipComponent> image,
                     ItemStack stack, int mx, int my) {
        screen.renderTooltip(pose, lines, image, mx, my, stack);
    }
}
