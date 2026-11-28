package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiGraphics.class)
public interface GuiGraphicsStateAccessor {

    /** Carries the scissor on top of the stack; peekScissorStack is NeoForge's, not vanilla's. */
    @Invoker("createDefaultTextParameters")
    ActiveTextCollector.Parameters minuit$textParameters(float opacity);

    @Accessor("guiRenderState")
    GuiRenderState minuit$state();
}
