package dev.dryaides.minuit.client;

import dev.dryaides.minuit.internal.ContainerLogic;
import dev.dryaides.minuit.internal.ScreenLogic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * A container screen whose look is a kit panel. The game keeps every slot rule (clicks, shift-click,
 * drag-split, number keys, Q, the carried item) through the menu and the server; the panel draws the
 * wells ({@code SlotGridComponent}, {@code PlayerInventoryComponent} on the menu's {@code SlotLayout}),
 * the labels and the hover in the theme, and its other widgets work as on a {@link MinuitScreen}.
 *
 * <p>Over a crafting or furnace menu the kit gives up the recipe book: the screen listens to no recipe
 * update and draws no recipe book button; the vanilla screen behind {@code toVanilla()} keeps it. A recipe
 * viewer (JEI, REI, EMI) still fills the craft slots through the menu, hidden or not, and draws its slot
 * highlights at the slot's vanilla place, not at {@code slotOffsetX/Y} (not tested). Its plugin reads
 * {@code itemUnderMouse} for its R and U keys, {@code extraAreas} for its exclusion zones and
 * {@code dropTargets} for items dragged from its list; minuit ships no such plugin.
 */
public abstract class MinuitContainerScreen<M extends AbstractContainerMenu> extends MinuitContainerScreenBody<M> {

    protected MinuitContainerScreen(M menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
        this(menu, inventory, title, imageWidth, imageHeight, null);
    }

    /** Over an open menu: {@code vanilla} is the screen {@link MinuitMenuScreens#over} passes the factory. */
    protected MinuitContainerScreen(M menu, Inventory inventory, Component title, int imageWidth, int imageHeight, Screen vanilla) {
        super(menu, inventory, title, vanilla);
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.inventoryLabelY = imageHeight - 94;
    }

    /**
     * NeoForge's hooks for the white slot hover, which a light theme loses: the slot components draw the
     * theme's hover instead. NeoForge 20.4 asks getSlotColor, 21.1 calls renderSlotHighlight; the other one
     * overrides nothing, as both do on Fabric, where the container mixin drops the static highlight.
     */
    public int getSlotColor(int index) {
        return 0;
    }

    protected void renderSlotHighlight(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partial) {
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        if (drawsBackground()) {
            super.renderBackground(graphics, mouseX, mouseY, partial);
        } else {
            // 1.20.4 and 1.21.1 draw the panel and wells from renderBg, which only the super call reaches.
            renderBg(graphics, partial, mouseX, mouseY);
        }
    }

    /** AbstractContainerScreen.renderBackground's dim, ahead of renderBg. */
    @Override
    public void renderTransparentBackground(GuiGraphics graphics) {
        ScreenLogic.gameBackdrop(new GuiDraw(graphics), this.panel, this.minecraft.level != null,
                () -> super.renderTransparentBackground(graphics), this.width, this.height);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double wheel = ContainerLogic.wheel(scrollX, scrollY, hasShiftDown());
        return this.logic.mouseScrolled(this.panel, mouseX, mouseY, wheel)
                || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
