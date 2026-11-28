package dev.dryaides.minuit.client;

import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.internal.MenuLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;

/**
 * The modpack's menu look ({@link MenuLook}) on 1.12.2 through Forge's screen events, since this version runs no
 * mixins. Pause and menu backgrounds are drawn over the game's when the screen has drawn its default background;
 * decor and container decor after the screen. The title screen draws panorama, logo and splash in one method, so
 * when the pack changes one of them the title is drawn here instead, line for line as the game's
 * {@code GuiMainMenu.drawScreen} with the pack's parts in place of the game's (fields opened by the access
 * transformer).
 */
@Internal
public final class MenuLooks {

    private static final ResourceLocation LOGO = new ResourceLocation("textures/gui/title/minecraft.png");
    private static final ResourceLocation EDITION = new ResourceLocation("textures/gui/title/edition.png");

    private MenuLooks() {
    }

    /** The screen's {@link MenuLook} kind, or null for minuit's own screens, containers and in-world screens but pause. */
    static String kind(GuiScreen screen) {
        if (screen instanceof GuiMainMenu) {
            return MenuLook.TITLE;
        }
        if (screen instanceof GuiIngameMenu) {
            return MenuLook.PAUSE;
        }
        if (screen == null || screen instanceof MinuitScreen || screen instanceof MinuitContainerScreen
                || screen instanceof GuiContainer || Minecraft.getMinecraft().world != null) {
            return null;
        }
        return MenuLook.MENUS;
    }

    /** The screen's visible buttons in the order the screen added them, the anchors {@code button.<n>} count in. */
    static List<Box> widgets(GuiScreen screen) {
        List<Box> out = new ArrayList<>();
        for (GuiButton b : screen.buttonList) {
            if (b.visible) {
                out.add(new Box("button." + out.size(), b.x, b.y, b.width, b.height));
            }
        }
        return out;
    }

    /** The pack's pause or menu background, over the game's dirt or dimmed world. */
    public static void background(GuiScreenEvent.BackgroundDrawnEvent event) {
        GuiScreen screen = event.getGui();
        String kind = MenuLook.on() ? kind(screen) : null;
        if (kind != null && !MenuLook.TITLE.equals(kind)) {
            MenuLook.background(new GuiDraw(), kind, screen.width, screen.height, () -> widgets(screen));
            GlStateManager.color(1F, 1F, 1F, 1F);
        }
    }

    /** Draws the title screen in the pack's look and cancels the game's, when the pack changes its parts. */
    public static void draw(GuiScreenEvent.DrawScreenEvent.Pre event) {
        if (event.getGui() instanceof GuiMainMenu && MenuLook.on() && MenuLook.titleChanged()) {
            title((GuiMainMenu) event.getGui(), event.getMouseX(), event.getMouseY(), event.getRenderPartialTicks());
            event.setCanceled(true);
        }
    }

    /** The pack's decor after the screen, and its container decor around a container's panel. */
    public static void drawn(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (!MenuLook.on()) {
            return;
        }
        GuiScreen screen = event.getGui();
        if (screen instanceof GuiContainer && !(screen instanceof MinuitContainerScreen)) {
            GuiContainer c = (GuiContainer) screen;
            MenuLook.containerDecor(new GuiDraw(), c.width, c.height, c.getGuiLeft(), c.getGuiTop(), c.getXSize(), c.getYSize());
        } else {
            String kind = kind(screen);
            if (kind != null) {
                MenuLook.over(new GuiDraw(), kind, screen.width, screen.height, () -> widgets(screen));
            }
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void title(GuiMainMenu g, int mouseX, int mouseY, float partial) {
        Minecraft mc = g.mc;
        GuiDraw d = new GuiDraw();
        if (!MenuLook.background(d, MenuLook.TITLE, g.width, g.height, () -> widgets(g))) {
            g.panoramaTimer += partial;
            GlStateManager.disableAlpha();
            g.renderSkybox(mouseX, mouseY, partial);
            GlStateManager.enableAlpha();
            d.gradient(0, 0, g.width, g.height, 0x80FFFFFF, 0x80FFFFFF, 0x00FFFFFF, 0x00FFFFFF);
            d.gradient(0, 0, g.width, g.height, 0, 0, 0x80000000, 0x80000000);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        if (!MenuLook.logo(d, g.width, 1F)) {
            int j = g.width / 2 - 137;
            mc.getTextureManager().bindTexture(LOGO);
            GlStateManager.color(1F, 1F, 1F, 1F);
            if (g.minceraftRoll < 1.0E-4D) {
                g.drawTexturedModalRect(j, 30, 0, 0, 99, 44);
                g.drawTexturedModalRect(j + 99, 30, 129, 0, 27, 44);
                g.drawTexturedModalRect(j + 99 + 26, 30, 126, 0, 3, 44);
                g.drawTexturedModalRect(j + 99 + 26 + 3, 30, 99, 0, 26, 44);
                g.drawTexturedModalRect(j + 155, 30, 0, 45, 155, 44);
            } else {
                g.drawTexturedModalRect(j, 30, 0, 0, 155, 44);
                g.drawTexturedModalRect(j + 155, 30, 0, 45, 155, 44);
            }
            mc.getTextureManager().bindTexture(EDITION);
            Gui.drawModalRectWithCustomSizedTexture(j + 88, 67, 0F, 0F, 98, 14, 128F, 16F);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        g.splashText = ForgeHooksClient.renderMainMenu(g, g.fontRenderer, g.width, g.height, g.splashText);
        if (!MenuLook.hideSplash()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((float) (g.width / 2 + 90), 70F, 0F);
            GlStateManager.rotate(-20F, 0F, 0F, 1F);
            float f = 1.8F - MathHelper.abs(MathHelper.sin((float) (Minecraft.getSystemTime() % 1000L) / 1000F * ((float) Math.PI * 2F)) * 0.1F);
            f = f * 100F / (float) (g.fontRenderer.getStringWidth(g.splashText) + 32);
            GlStateManager.scale(f, f, f);
            g.drawCenteredString(g.fontRenderer, g.splashText, 0, -8, -256);
            GlStateManager.popMatrix();
        }
        List<String> brandings = Lists.reverse(FMLCommonHandler.instance().getBrandings(true));
        for (int line = 0; line < brandings.size(); line++) {
            String brand = brandings.get(line);
            if (!Strings.isNullOrEmpty(brand)) {
                g.drawString(g.fontRenderer, brand, 2, g.height - (10 + line * (g.fontRenderer.FONT_HEIGHT + 1)), 0xFFFFFF);
            }
        }
        g.drawString(g.fontRenderer, "Copyright Mojang AB. Do not distribute!", g.widthCopyrightRest, g.height - 10, -1);
        if (mouseX > g.widthCopyrightRest && mouseX < g.widthCopyrightRest + g.widthCopyright && mouseY > g.height - 10
                && mouseY < g.height && Mouse.isInsideWindow()) {
            Gui.drawRect(g.widthCopyrightRest, g.height - 1, g.widthCopyrightRest + g.widthCopyright, g.height, -1);
        }
        if (g.openGLWarning1 != null && !g.openGLWarning1.isEmpty()) {
            Gui.drawRect(g.openGLWarningX1 - 2, g.openGLWarningY1 - 2, g.openGLWarningX2 + 2, g.openGLWarningY2 - 1, 0x55200000);
            g.drawString(g.fontRenderer, g.openGLWarning1, g.openGLWarningX1, g.openGLWarningY1, -1);
            g.drawString(g.fontRenderer, g.openGLWarning2, (g.width - g.openGLWarning2Width) / 2, g.buttonList.get(0).y - 12, -1);
        }
        for (GuiButton b : g.buttonList) {
            b.drawButton(mc, mouseX, mouseY, partial);
        }
        for (int i = 0; i < g.labelList.size(); i++) {
            g.labelList.get(i).drawLabel(mc, mouseX, mouseY);
        }
        if (g.areRealmsNotificationsEnabled()) {
            g.realmsNotification.drawScreen(mouseX, mouseY, partial);
        }
        if (g.modUpdateNotification != null) {
            g.modUpdateNotification.drawScreen(mouseX, mouseY, partial);
        }
    }
}
