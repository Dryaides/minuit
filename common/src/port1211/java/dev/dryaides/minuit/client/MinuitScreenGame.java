package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ScreenLogic;
import net.minecraft.network.chat.Component;

/** {@link MinuitScreen}'s overrides of the game's screen methods, 1.21.1: the background with the panorama and the blur. */
abstract class MinuitScreenGame extends MinuitScreenBody {

    MinuitScreenGame(Component title) {
        super(title);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.logic.mouseScrolled(this.panel, mouseX, mouseY, scrollY)
                || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (!drawsBackground()) {
            return;
        }
        if (!ScreenLogic.ownsBackdrop(this.panel)) {
            ScreenLogic.gameMenuBackdrop(new GuiDraw(graphics), this.panel, this.minecraft.level != null,
                    () -> super.renderBackground(graphics, mouseX, mouseY, partial), () -> { }, this.width, this.height);
            return;
        }
        if (this.minecraft.level == null) {
            this.renderPanorama(graphics, partial);
        }
        if (ScreenLogic.keepsBlur(this.panel)) {
            this.renderBlurredBackground(partial);
        }
    }
}
