package dev.dryaides.minuit.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Matrix4f;
import net.minecraft.client.gui.GuiComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The batched fill the tooltip box is made of; apart from {@link GuiComponentInvoker}, whose overload of the same name would clash in the refmap. */
@Mixin(GuiComponent.class)
public interface GuiComponentBatchInvoker {

    @Invoker("fillGradient")
    static void minuit$fillGradient(Matrix4f pose, BufferBuilder buffer, int x0, int y0, int x1, int y1, int z,
                                    int from, int to) {
        throw new AssertionError();
    }
}
