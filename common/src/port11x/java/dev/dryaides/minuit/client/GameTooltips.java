package dev.dryaides.minuit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.ItemTipLook;
import dev.dryaides.minuit.Theme;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/**
 * The game's tooltip box in the player's theme on 1.19.2 and 1.18.2, for the {@code Screen} tooltip mixin on both
 * loaders. These versions batch the box's fills into the shared builder already begun when Forge's colour event
 * fires, so the frame cannot draw from that event as on 1.20.1: the mixin drops the fills and draws the frame once
 * the batch is uploaded.
 *
 * <p>Client only.
 */
@Internal
public final class GameTooltips {

    /** The depth the game draws its tooltip at, over the items of a screen. */
    public static final int DEPTH = 400;

    /** The game's own background ink for the box, before any mod recolours it. */
    public static final int GAME_BACKGROUND = 0xF0100010;

    private static Theme armed;

    private GameTooltips() {
    }

    /** The theme of the minuit tip the game draws during this call, or null; the game draws tooltips at once here. */
    static void arm(Theme theme) {
        armed = theme;
    }

    /**
     * Starts the tooltip whose lines fill {@code x, y, w, h}: the look to draw its box in (the armed minuit tip's
     * theme, else the player's when they theme the game's tooltips), or null to leave the game's box, also when
     * {@code gameBox} is false (a mod or the item chose its own colours).
     */
    public static ItemTipLook open(int x, int y, int w, int h, boolean gameBox) {
        ItemTipLook look = gameBox && armed != null ? ItemTipLook.begin(armed)
                : ItemTipLook.begin(gameBox && MinuitClient.themedItemTips());
        ItemTipLook.box(x, y, w, h);
        return look;
    }

    /** Draws {@code look}'s frame round lines at {@code x, y, w, h}, {@code z} deep. */
    public static void frame(PoseStack pose, ItemTipLook look, int x, int y, int w, int h, int z) {
        pose.pushPose();
        try {
            pose.translate(0.0D, 0.0D, z);
            look.frame(new GuiDraw(pose), x, y, w, h);
        } finally {
            pose.popPose();
        }
    }

    /** The height of tooltip lines, as the game measures them for its box: a lone line drops its 2 pixels of gap. */
    public static int height(List<ClientTooltipComponent> lines) {
        int h = lines.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent line : lines) {
            h += line.getHeight();
        }
        return h;
    }
}
