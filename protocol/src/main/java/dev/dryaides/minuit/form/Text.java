package dev.dryaides.minuit.form;

import java.util.List;

/** A string a player reads: a literal, or a translatable key with a fallback and a style role. */
public sealed interface Text {

    static Text lit(String text) {
        return new Lit(text);
    }

    static Text tr(String key, String fallback, Text... args) {
        return new Tr(key, fallback, List.of(args), Style.PLAIN);
    }

    record Lit(String text) implements Text {
    }

    /** Shown as {@code fallback} when the client has no entry for {@code key}. */
    record Tr(String key, String fallback, List<Text> args, Style style) implements Text {
        public Tr {
            args = List.copyOf(args);
        }
    }

    /**
     * The theme picks the colour of each role; {@link #wire()} is its byte. GOOD and BAD came with
     * {@code playerlist/1}: on {@code minuit:screen} they go out as {@link #screenWire()}, the byte a 2.x client reads.
     */
    enum Style {
        PLAIN, MUTED, ACCENT, WARN, GOOD, BAD;

        public int wire() {
            return ordinal();
        }

        public int screenWire() {
            return this == GOOD ? ACCENT.wire() : this == BAD ? WARN.wire() : wire();
        }
    }
}
