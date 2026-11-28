package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ScreenLogic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** {@link MinuitScreen}'s overrides of the game's screen methods, 1.20.1: Screen.render draws no background, so the screen asks for it. */
abstract class MinuitScreenGame extends MinuitScreenBody {

    MinuitScreenGame(Component title) {
        super(title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        // 1.20.1's Screen.render draws no background: each screen asks for it, as 1.21.1 does by itself.
        if (drawsBackground() && !ScreenLogic.ownsBackdrop(this.panel)) {
            ScreenLogic.gameBackdrop(new GuiDraw(graphics), this.panel, this.minecraft.level != null, () -> this.renderBackground(graphics), this.width, this.height);
        }
        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scroll) {
        return this.logic.mouseScrolled(this.panel, mouseX, mouseY, scroll)
                || super.mouseScrolled(mouseX, mouseY, scroll);
    }
}
