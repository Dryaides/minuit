package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The game's held item name ticks; set to 0 while minuit's held item card replaces that line. */
@Mixin(Gui.class)
public interface GuiHighlightAccessor {

    @Accessor("toolHighlightTimer")
    void minuit$toolHighlightTimer(int ticks);
}
