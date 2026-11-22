package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Matrix4f;
import net.minecraft.client.gui.GuiComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's batched gradient fill, for the tooltip box fills {@link ScreenTooltipMixin} lets through. */
@Mixin(GuiComponent.class)
public interface GuiComponentAccessor {

    @Invoker("fillGradient")
    static void minuit$fillGradient(Matrix4f pose, BufferBuilder buffer, int x0, int y0, int x1, int y1, int z,
                                    int from, int to) {
        throw new AssertionError();
    }
}
