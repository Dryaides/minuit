package dev.dryaides.minuit.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.draw.RichText;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.widget.Tip;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The calls of {@link GuiDraw} that 1.16.5 makes its own way: the fixed-function GL matrix and colour. */
final class GuiDrawPort {

    private GuiDrawPort() {
    }

    /** Runs an item renderer call with the pose on the GL matrix, where that renderer reads it. */
    @SuppressWarnings("deprecation")
    static void posed(PoseStack pose, Runnable draw) {
        RenderSystem.pushMatrix();
        RenderSystem.multMatrix(pose.last().pose());
        draw.run();
        RenderSystem.popMatrix();
    }

    static void itemTooltip(Screen screen, PoseStack pose, ItemStack stack, int x, int y) {
        screen.renderComponentTooltip(pose, screen.getTooltipFromItem(stack), x, y);
    }

    /** 1.16.5 has no tooltip components to hand a tip to: the caller falls back to the base's drawing. */
    static boolean tip(Screen screen, PoseStack pose, Font font, Tip tip, int x, int y, Theme theme) {
        return false;
    }

    static Style style(int color, int style) {
        Style s = Style.EMPTY.withColor(TextColor.fromRgb(color & 0xFFFFFF))
                .withBold((style & RichText.BOLD) != 0)
                .withItalic((style & RichText.ITALIC) != 0)
                .withUnderlined((style & RichText.UNDERLINE) != 0);
        // 1.16.5 has no withStrikethrough or withObfuscated: the formatting codes set them.
        if ((style & RichText.STRIKE) != 0) {
            s = s.applyFormat(ChatFormatting.STRIKETHROUGH);
        }
        if ((style & RichText.OBFUSCATED) != 0) {
            s = s.applyFormat(ChatFormatting.OBFUSCATED);
        }
        return s;
    }

    /** The texture blits take no colour: the colour goes through the GL colour, with blending on. */
    @SuppressWarnings("deprecation")
    static void textured(int argb, Runnable blit) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f((argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F,
                (argb >>> 24) / 255F);
        blit.run();
        RenderSystem.color4f(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    static void bind(ResourceLocation texture) {
        Minecraft.getInstance().getTextureManager().bind(texture);
    }
}
