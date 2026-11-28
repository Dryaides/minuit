package dev.dryaides.minuit.hud;

import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.wire.Limits;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The player list card a server sends on {@code minuit:hud}: header lines, the columns after each player's head and
 * name, footer lines, and {@code replace}, the server's request that minuit draw the card in place of the game's
 * list (the player's own choice wins over it). The values of the columns go separately, as {@link Value}s.
 *
 * <pre>{@code
 * PlayerList card = PlayerList.replacing()
 *         .header(PlayerList.Line.of(Text.lit("Myth SMP")))
 *         .column(new PlayerList.Column("deaths", Text.Style.BAD, new Image.Item("minecraft:skeleton_skull")))
 *         .build();
 * }</pre>
 */
public record PlayerList(boolean replace, List<Line> header, List<Column> columns, List<Line> footer) {

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]{1,32}");

    public PlayerList {
        header = lines(header, "header");
        footer = lines(footer, "footer");
        columns = List.copyOf(columns);
        if (columns.size() > Limits.HUD_COLUMNS) {
            throw new IllegalArgumentException(columns.size() + " columns, cap " + Limits.HUD_COLUMNS);
        }
        for (int i = 0; i < columns.size(); i++) {
            for (int j = 0; j < i; j++) {
                if (columns.get(j).id().equals(columns.get(i).id())) {
                    throw new IllegalArgumentException("column " + columns.get(i).id() + " twice");
                }
            }
        }
    }

    /** A card the server asks minuit to draw in place of the game's list. */
    public static Builder replacing() {
        return new Builder(true);
    }

    /** A card held for a client mod or the player's own switch: the server does not ask for the replacement. */
    public static Builder card() {
        return new Builder(false);
    }

    /** The column {@code id}, or null. */
    public Column column(String id) {
        for (Column column : this.columns) {
            if (column.id().equals(id)) {
                return column;
            }
        }
        return null;
    }

    private static List<Line> lines(List<Line> lines, String what) {
        List<Line> copy = List.copyOf(lines);
        if (copy.size() > Limits.HUD_LINES) {
            throw new IllegalArgumentException(copy.size() + " " + what + " lines, cap " + Limits.HUD_LINES);
        }
        return copy;
    }

    static boolean validId(String id) {
        return ID.matcher(id).matches();
    }

    public static final class Builder {
        private final boolean replace;
        private final List<Line> header = new ArrayList<>();
        private final List<Column> columns = new ArrayList<>();
        private final List<Line> footer = new ArrayList<>();

        private Builder(boolean replace) {
            this.replace = replace;
        }

        public Builder header(Line line) {
            this.header.add(Objects.requireNonNull(line));
            return this;
        }

        public Builder column(Column column) {
            this.columns.add(Objects.requireNonNull(column));
            return this;
        }

        public Builder footer(Line line) {
            this.footer.add(Objects.requireNonNull(line));
            return this;
        }

        public PlayerList build() {
            return new PlayerList(this.replace, this.header, this.columns, this.footer);
        }
    }

    /** Texts and images drawn in a row. */
    public record Line(List<Part> parts) {

        public Line {
            parts = List.copyOf(parts);
            if (parts.size() > Limits.LINE_PARTS) {
                throw new IllegalArgumentException(parts.size() + " parts in a line, cap " + Limits.LINE_PARTS);
            }
        }

        public static Line of(Text text) {
            return new Line(List.of(new Words(text)));
        }

        public static Line of(Part... parts) {
            return new Line(List.of(parts));
        }

        /** The line as a vanilla client gets it: the texts' plain words, images left out. */
        public String plain() {
            StringBuilder out = new StringBuilder();
            for (Part part : this.parts) {
                if (part instanceof Words words) {
                    out.append(PlayerList.plain(words.text()));
                }
            }
            return out.toString();
        }
    }

    public sealed interface Part permits Words, Icon {
    }

    public record Words(Text text) implements Part {
        public Words {
            Objects.requireNonNull(text);
        }
    }

    public record Icon(Image image) implements Part {
        public Icon {
            Objects.requireNonNull(image);
        }
    }

    /** A column after the head and name: an int is drawn in {@code style}; {@code image} heads it, or null. */
    public record Column(String id, Text.Style style, Image image) {
        public Column {
            if (!validId(id)) {
                throw new IllegalArgumentException("column id " + id);
            }
            Objects.requireNonNull(style);
        }
    }

    /** One player's value in one column; a later value for the same player and column replaces it. */
    public sealed interface Value permits Number, Said {
        UUID player();

        String column();
    }

    public record Number(UUID player, String column, int value) implements Value {
        public Number {
            Objects.requireNonNull(player);
            if (!validId(column)) {
                throw new IllegalArgumentException("column id " + column);
            }
        }
    }

    /** A value drawn as a text, in its own style, or the column's when plain. */
    public record Said(UUID player, String column, Text text) implements Value {
        public Said {
            Objects.requireNonNull(player);
            Objects.requireNonNull(text);
            if (!validId(column)) {
                throw new IllegalArgumentException("column id " + column);
            }
        }
    }

    /** The words of a text with no translation table: a literal, or a key's fallback. */
    public static String plain(Text text) {
        return text instanceof Text.Lit lit ? lit.text() : ((Text.Tr) text).fallback();
    }
}
