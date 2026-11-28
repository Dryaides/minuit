package dev.dryaides.minuit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.theme.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The game's tooltip box in the player's theme on 1.16.5 to 1.19.2, for the {@code Screen} tooltip mixins (and, on
 * Forge 1.16.5, the item tooltip events). These versions batch the box's fills into the shared builder already begun when Forge's colour event
 * fires, so the frame cannot draw from that event as on 1.20.1: the mixin drops the fills and draws the frame once
 * the batch is uploaded.
 */
@Internal
public final class GameTooltips {

    /** The depth the game draws its tooltip at, over the items of a screen. */
    public static final int DEPTH = 400;

    /** The game's own background ink for the box, before any mod recolours it. */
    public static final int GAME_BACKGROUND = 0xF0100010;

    private static Theme armed;
    private static List<FormattedText> blanked;
    private static List<FormattedText> held;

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

    /**
     * Forge 1.16.5 item tooltips, which Forge draws in white with no hook on the ink: once the frame is drawn, draws
     * {@code lines} (the box at {@code x, y}, {@code h} high) in the look's inks and blanks them in Forge's list, so
     * its own pass draws nothing; {@link #restore} puts them back. A read-only list keeps the game's inks.
     */
    @SuppressWarnings("unchecked")
    public static void text(PoseStack pose, Font font, List<? extends FormattedText> lines, int x, int y, int h) {
        ItemTipLook look = ItemTipLook.current();
        if (look == null || lines.isEmpty() || blanked != null) {
            return;
        }
        List<FormattedText> list = (List<FormattedText>) lines;
        List<FormattedText> copy = new ArrayList<>(list);
        try {
            for (int i = 0; i < list.size(); i++) {
                list.set(i, FormattedText.EMPTY);
            }
        } catch (UnsupportedOperationException e) {
            return;
        }
        blanked = list;
        held = copy;
        // Forge adds 2 below the title lines when more follow; the title is taken as one line
        boolean gap = copy.size() > 1 && h > 8 + (copy.size() - 1) * 10;
        pose.pushPose();
        try {
            pose.translate(0.0D, 0.0D, DEPTH);
            int lineY = y;
            for (int i = 0; i < copy.size(); i++) {
                FormattedText line = copy.get(i);
                if (line != null) {
                    font.draw(pose, legible(Language.getInstance().getVisualOrder(line), look), x, lineY,
                            look.nextInk() | 0xFF000000);
                }
                lineY += i == 0 && gap ? 12 : 10;
            }
        } finally {
            pose.popPose();
        }
    }

    /** Puts back the lines {@link #text} blanked, once Forge drew them. */
    public static void restore() {
        if (blanked == null) {
            return;
        }
        for (int i = 0; i < held.size() && i < blanked.size(); i++) {
            blanked.set(i, held.get(i));
        }
        blanked = null;
        held = null;
    }

    private static FormattedCharSequence legible(FormattedCharSequence text, ItemTipLook look) {
        return sink -> text.accept((index, style, codepoint) -> {
            TextColor color = style.getColor();
            return sink.accept(index, color == null ? style
                    : style.withColor(TextColor.fromRgb(look.inkOf(color.getValue()) & 0xFFFFFF)), codepoint);
        });
    }
}
