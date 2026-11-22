package dev.dryaides.minuit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemView;
import dev.dryaides.minuit.TipDelay;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.internal.ContainerTab;
import dev.dryaides.minuit.internal.ItemTipTable;
import net.minecraft.world.item.ItemStack;

/**
 * Declared item tips ({@code ItemTipRules}) on 1.16.5, which has no tooltip parts: the hook cancels the game's
 * tooltip for a stack a rule claims and this draws the whole tip in its place. Forge calls it from
 * {@code RenderTooltipEvent.Pre}, Fabric from a mixin on the stack overload.
 */
@Internal
public final class ItemTipDraw {

    /** True on Fabric, where the mixin carries the hook; Forge leaves it false and uses its event. */
    public static volatile boolean mixinPath;

    private static final TipDelay DELAY = new TipDelay();
    private static boolean drawing;

    private ItemTipDraw() {
    }

    /** Draws the declared tip of {@code stack} at the mouse; true when it did, so the caller drops the game's. */
    public static boolean draw(PoseStack pose, ItemStack stack, int mouseX, int mouseY) {
        // drawing: an item part fetches the game's lines, which must not fire the rule again
        if (drawing || stack == null || stack.isEmpty() || ItemTipTable.GAME.isEmpty()) {
            return false;
        }
        ItemView view = MinuitItems.view(stack);
        ItemTipTable.Pick pick = ItemTipTable.GAME.pick(view);
        if (pick.none()) {
            return false;
        }
        drawing = true;
        pose.pushPose();
        pose.translate(0, 0, 400);
        try {
            DELAY.draw(new GuiDraw(pose), MinuitClient.themedItemTips() ? Themes.byId(ContainerTab.THEME_ID) : null,
                    pick.whole(view), mouseX, mouseY, null);
        } finally {
            pose.popPose();
            drawing = false;
        }
        return true;
    }
}
