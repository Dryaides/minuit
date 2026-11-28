package dev.dryaides.minuit.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The calls of {@link GuiDraw} that 1.18.2 and 1.19.2 make their own way: the model-view stack and shaders. */
final class GuiDrawPort {

    private GuiDrawPort() {
    }

    /** Runs an item renderer call with the pose on the model-view stack, where that renderer reads it. */
    static void posed(PoseStack pose, Runnable draw) {
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        draw.run();
        view.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    static void itemTooltip(Screen screen, PoseStack pose, ItemStack stack, int x, int y) {
        TipPipe.item(screen, pose, stack, x, y);
    }

    static boolean tip(Screen screen, PoseStack pose, Font font, Tip tip, int x, int y, Theme theme) {
        return TipPipe.render(screen, pose, font, tip, x, y, theme);
    }

    static Style style(int color, int style) {
        return Style.EMPTY.withColor(color & 0xFFFFFF)
                .withBold((style & RichText.BOLD) != 0)
                .withItalic((style & RichText.ITALIC) != 0)
                .withUnderlined((style & RichText.UNDERLINE) != 0)
                .withStrikethrough((style & RichText.STRIKE) != 0)
                .withObfuscated((style & RichText.OBFUSCATED) != 0);
    }

    /** The texture blits take no colour: the colour goes through the shader colour, with blending on. */
    static void textured(int argb, Runnable blit) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F,
                (argb >>> 24) / 255F);
        blit.run();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    static void bind(ResourceLocation texture) {
        RenderSystem.setShaderTexture(0, texture);
    }
}
