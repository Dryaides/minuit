package dev.dryaides.minuit.mixin.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The HUD's subtitle box, which a full-screen minuit panel draws again over its face. */
@Mixin(Gui.class)
public interface GuiSubtitlesAccessor {

    @Accessor("subtitleOverlay")
    SubtitleOverlay minuit$subtitleOverlay();

    /** The game's held item name ticks; set to 0 while minuit's held item card replaces that line. */
    @Accessor("toolHighlightTimer")
    void minuit$toolHighlightTimer(int ticks);
}
