package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.Internal;
import dev.dryaides.minuit.Span;

import java.util.ArrayList;
import java.util.List;

/**
 * The few lines of the game's item tooltip a held item's card keeps. The name always; then the blocks the game
 * opens with a line ending in a colon ("When in Main Hand:", "When on Legs:") with their lines, which say what the
 * item does; then the other lines (enchantments, lore, a mod's lines) in the game's order. Blank lines and the item
 * id the advanced tooltips add are dropped. Past {@code max} lines, the last kept line becomes "...".
 */
@Internal
public final class HeldCardLines {

    /** The card's lines, name included, in the game's order. */
    public record Picked(List<List<Span>> lines, boolean cut) {
    }

    private HeldCardLines() {
    }

    public static Picked pick(List<List<Span>> game, String itemId, int max) {
        List<List<Span>> lines = new ArrayList<>();
        List<Integer> rank = new ArrayList<>();
        boolean inBlock = false;
        for (int i = 0; game != null && i < game.size(); i++) {
            List<Span> line = game.get(i);
            String text = plain(line).trim();
            if (text.isEmpty()) {
                inBlock = false;
                continue;
            }
            if (lines.isEmpty()) {
                lines.add(line);
                rank.add(0);
                continue;
            }
            if (text.equals(itemId)) {
                continue;
            }
            if (text.endsWith(":")) {
                inBlock = true;
            }
            lines.add(line);
            rank.add(inBlock ? 1 : 2);
        }
        if (lines.size() <= max) {
            return new Picked(lines, false);
        }
        boolean[] keep = new boolean[lines.size()];
        int room = Math.max(1, max - 1);
        for (int r = 0; r <= 2 && room > 0; r++) {
            for (int i = 0; i < lines.size() && room > 0; i++) {
                if (rank.get(i) == r) {
                    keep[i] = true;
                    room--;
                }
            }
        }
        List<List<Span>> out = new ArrayList<>(max);
        for (int i = 0; i < lines.size(); i++) {
            if (keep[i]) {
                out.add(lines.get(i));
            }
        }
        if (max > 1) {
            out.add(List.of(Span.of("...", dev.dryaides.minuit.Palette.Role.TEXT_SOFT)));
        }
        return new Picked(out, true);
    }

    static String plain(List<Span> line) {
        StringBuilder b = new StringBuilder();
        for (Span s : line) {
            if (s.text() != null) {
                b.append(s.text());
            }
        }
        return b.toString();
    }
}
