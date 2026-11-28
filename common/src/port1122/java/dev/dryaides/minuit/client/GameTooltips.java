package dev.dryaides.minuit.client;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.internal.ItemTipLook;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The game's tooltip box in the player's theme on 1.12.2, from Forge's tooltip events: every tooltip goes through
 * Forge's drawing there. The colour event clears the game's colours when the theme draws the box, the frame is drawn
 * once the box is laid, then the lines in the look's inks in place of Forge's white ones.
 */
@Internal
public final class GameTooltips {

    /** The game's own background ink for the box, before any mod recolours it. */
    public static final int GAME_BACKGROUND = 0xF0100010;
    /** The depth Forge draws the tooltip at. */
    private static final float DEPTH = 300F;
    private static final String FORMATS = "0123456789abcdef";

    private static List<String> blanked;
    private static List<String> held;

    private GameTooltips() {
    }

    /**
     * Starts a tooltip whose colours, after every mod had its say, are {@code background} and the borders; true when
     * the theme draws its box, so the caller clears those colours.
     */
    public static boolean colours(int x, int y, boolean gameBox) {
        ItemTipLook look = ItemTipLook.begin(gameBox && MinuitClient.themedItemTips());
        ItemTipLook.box(x, y, 0, 0);
        return look != null;
    }

    /**
     * Draws the frame round lines at {@code x, y, w, h}, once Forge laid its (cleared) box, then {@code lines} in the
     * look's inks, blanked in Forge's list so its white pass draws nothing; {@link #text} puts them back. A read-only
     * list keeps the game's inks.
     */
    public static void box(int x, int y, int w, int h, List<String> lines, FontRenderer font) {
        ItemTipLook look = ItemTipLook.current();
        if (look == null) {
            return;
        }
        ItemTipLook.box(x, y, w, h);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0F, 0F, DEPTH);
            look.frame(new GuiDraw(), x, y, w, h);
            lines(look, lines, font, x, y, h);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static void lines(ItemTipLook look, List<String> lines, FontRenderer font, int x, int y, int h) {
        if (lines.isEmpty() || blanked != null) {
            return;
        }
        List<String> copy = new ArrayList<>(lines);
        try {
            for (int i = 0; i < lines.size(); i++) {
                lines.set(i, "");
            }
        } catch (UnsupportedOperationException e) {
            return;
        }
        blanked = lines;
        held = copy;
        // Forge adds 2 below the title lines when more follow; the title is taken as one line
        boolean gap = copy.size() > 1 && h > 8 + (copy.size() - 1) * 10;
        int lineY = y;
        for (int i = 0; i < copy.size(); i++) {
            if (copy.get(i) != null) {
                line(look, font, copy.get(i), x, lineY, look.nextInk());
            }
            lineY += i == 0 && gap ? 12 : 10;
        }
    }

    /** One line, span by span: a colour code takes the look's ink of that chat colour, the other codes stay. */
    private static void line(ItemTipLook look, FontRenderer font, String text, int x, int y, int ink) {
        int color = ink;
        StringBuilder styles = new StringBuilder();
        StringBuilder span = new StringBuilder();
        int at = x;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\u00a7' || i + 1 >= text.length()) {
                span.append(c);
                continue;
            }
            char code = Character.toLowerCase(text.charAt(++i));
            int index = FORMATS.indexOf(code);
            if (index < 0 && code != 'r') {
                styles.append('\u00a7').append(code);
                continue;
            }
            at = span(font, styles, span, at, y, color);
            styles.setLength(0);
            color = index < 0 ? ink : look.inkOf(chat(index));
        }
        span(font, styles, span, at, y, color);
    }

    private static int span(FontRenderer font, StringBuilder styles, StringBuilder span, int x, int y, int color) {
        if (span.length() == 0) {
            return x;
        }
        String text = styles + span.toString();
        span.setLength(0);
        font.drawString(text, x, y, color | 0xFF000000, false);
        return x + font.getStringWidth(text);
    }

    /** The game's colour of format code {@code index} (0 to f), as {@code FontRenderer} builds its table. */
    private static int chat(int index) {
        int j = (index >> 3 & 1) * 85;
        int r = (index >> 2 & 1) * 170 + j;
        int g = (index >> 1 & 1) * 170 + j;
        int b = (index & 1) * 170 + j;
        if (index == 6) {
            r += 85;
        }
        return r << 16 | g << 8 | b;
    }

    /** After the text: Forge's list gets its lines back, and what is drawn next keeps the game's colours. */
    public static void text() {
        if (blanked != null) {
            for (int i = 0; i < held.size() && i < blanked.size(); i++) {
                blanked.set(i, held.get(i));
            }
            blanked = null;
            held = null;
        }
        if (ItemTipLook.current() != null) {
            ItemTipLook.end();
        }
    }
}
