package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.TipDelay;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.ItemTipTable;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/**
 * Declared item tips ({@code ItemTipRules}) on 1.12.2, from Forge's {@code RenderTooltipEvent.Pre}: for a stack a
 * rule claims, the event is cancelled and this draws the whole tip. Tag rules read ore dictionary names.
 */
@Internal
public final class ItemTipDraw {

    private static final TipDelay DELAY = new TipDelay();
    private static boolean drawing;

    private ItemTipDraw() {
    }

    /** Draws the declared tip of {@code stack} at the mouse; true when it did, so the caller cancels the game's. */
    public static boolean draw(ItemStack stack, int mouseX, int mouseY) {
        // drawing: an item part draws the game's lines through the same event, which must not fire the rule again
        if (drawing || stack == null || stack.isEmpty() || ItemTipTable.GAME.isEmpty()) {
            return false;
        }
        ItemView view = MinuitItems.view(stack);
        ItemTipTable.Pick pick = ItemTipTable.GAME.pick(view);
        if (pick.none()) {
            return false;
        }
        drawing = true;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 400);
        try {
            DELAY.draw(new GuiDraw(), MinuitClient.themedItemTips() ? Themes.byId(ContainerTab.THEME_ID) : null,
                    pick.whole(view), mouseX, mouseY, null);
        } finally {
            GlStateManager.popMatrix();
            // the slot's item drew lit just before; later fills would come out shaded
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            drawing = false;
        }
        return true;
    }
}
