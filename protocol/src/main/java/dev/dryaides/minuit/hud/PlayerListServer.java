package dev.dryaides.minuit.hud;

import dev.dryaides.minuit.wire.HudMessage;
import dev.dryaides.minuit.wire.Limits;
import dev.dryaides.minuit.wire.WireException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The player list card each player sees, over a transport for the player type {@code P}: sent on {@code minuit:hud}
 * to a client that announced {@code playerlist/1}, and to any other client as vanilla's own header, footer and list
 * objective through {@link Vanilla}. Call it on the server's main thread.
 *
 * <pre>{@code
 * lists.show(player, PlayerList.replacing().header(PlayerList.Line.of(Text.lit("Myth SMP")))
 *         .column(new PlayerList.Column("deaths", Text.Style.BAD, new Image.Item("minecraft:skeleton_skull")))
 *         .build());
 * lists.values(player, List.of(new PlayerList.Number(frisou, "deaths", 11)));
 * }</pre>
 */
public final class PlayerListServer<P> {

    /** What the server's game can show a client without minuit. */
    public interface Vanilla<P> {

        /** True when the player's client reads {@code minuit:hud} (its hello carries {@code playerlist/1}). */
        boolean hasPlayerList(P player);

        /** Sets the game's list header and footer, lines joined by {@code \n}; empty strings clear them. */
        void headerFooter(P player, String header, String footer);

        /**
         * Shows {@code scores} as the list objective titled {@code title}, adding to the scores shown before; a null
         * title takes the objective away.
         */
        void scores(P player, String title, Map<UUID, Integer> scores);
    }

    private final BiConsumer<P, byte[]> send;
    private final Vanilla<P> vanilla;
    private final Map<Object, PlayerList> shown = new HashMap<>();
    /** Per player, the values sent, so a hello that comes after them gets the whole card. */
    private final Map<Object, Map<List<Object>, PlayerList.Value>> sent = new HashMap<>();
    private Function<P, ?> key = p -> p;

    public PlayerListServer(BiConsumer<P, byte[]> send, Vanilla<P> vanilla) {
        this.send = send;
        this.vanilla = vanilla;
    }

    /** Keeps each player's card under {@code key} instead of the player object, such as a UUID. */
    public PlayerListServer<P> keyedBy(Function<P, ?> key) {
        this.key = key;
        return this;
    }

    /** Shows {@code card} to the player, in place of the card shown before; values of its kept columns stay. */
    public void show(P player, PlayerList card) {
        PlayerList before = this.shown.put(this.key.apply(player), card);
        if (this.vanilla.hasPlayerList(player)) {
            this.send.accept(player, new HudMessage.Set(card).encode());
            return;
        }
        this.vanilla.headerFooter(player, plain(card.header()), plain(card.footer()));
        String title = scoreColumn(card);
        if (before != null && scoreColumn(before) != null && !scoreColumn(before).equals(title)) {
            this.vanilla.scores(player, null, Map.of());
        }
    }

    /** Sets the player's view of these values, split over as many messages as the caps need. */
    public void values(P player, Collection<? extends PlayerList.Value> values) {
        Map<List<Object>, PlayerList.Value> mine = this.sent.computeIfAbsent(this.key.apply(player), k -> new LinkedHashMap<>());
        for (PlayerList.Value value : values) {
            mine.put(List.of(value.player(), value.column()), value);
        }
        if (this.vanilla.hasPlayerList(player)) {
            List<PlayerList.Value> all = new ArrayList<>(values);
            for (int from = 0; from < all.size(); from += Limits.HUD_VALUES) {
                sendValues(player, all.subList(from, Math.min(all.size(), from + Limits.HUD_VALUES)));
            }
            return;
        }
        PlayerList card = this.shown.get(this.key.apply(player));
        String title = card == null ? null : scoreColumn(card);
        if (title == null) {
            return;
        }
        Map<UUID, Integer> scores = new LinkedHashMap<>();
        for (PlayerList.Value value : values) {
            if (value instanceof PlayerList.Number number && number.column().equals(title)) {
                scores.put(number.player(), number.value());
            }
        }
        if (!scores.isEmpty()) {
            this.vanilla.scores(player, title, scores);
        }
    }

    /** Takes the card away: the game's own list comes back. */
    public void clear(P player) {
        PlayerList before = this.shown.remove(this.key.apply(player));
        this.sent.remove(this.key.apply(player));
        if (this.vanilla.hasPlayerList(player)) {
            this.send.accept(player, new HudMessage.Clear().encode());
        } else if (before != null) {
            this.vanilla.headerFooter(player, "", "");
            if (scoreColumn(before) != null) {
                this.vanilla.scores(player, null, Map.of());
            }
        }
    }

    /** The player left the server. */
    public void left(P player) {
        this.shown.remove(this.key.apply(player));
        this.sent.remove(this.key.apply(player));
    }

    /**
     * The player's hello came after their card was shown the vanilla way: the vanilla header, footer and objective
     * go, and the card and its values go out on {@code minuit:hud}. The transport calls it on each hello.
     */
    public void hello(P player) {
        PlayerList card = this.shown.get(this.key.apply(player));
        if (card == null || !this.vanilla.hasPlayerList(player)) {
            return;
        }
        this.vanilla.headerFooter(player, "", "");
        if (scoreColumn(card) != null) {
            this.vanilla.scores(player, null, Map.of());
        }
        this.send.accept(player, new HudMessage.Set(card).encode());
        Map<List<Object>, PlayerList.Value> values = this.sent.get(this.key.apply(player));
        if (values != null) {
            List<PlayerList.Value> all = new ArrayList<>(values.values());
            for (int from = 0; from < all.size(); from += Limits.HUD_VALUES) {
                sendValues(player, all.subList(from, Math.min(all.size(), from + Limits.HUD_VALUES)));
            }
        }
    }

    /** The card the player sees now, or null. */
    public PlayerList card(P player) {
        return this.shown.get(this.key.apply(player));
    }

    private void sendValues(P player, List<PlayerList.Value> values) {
        byte[] bytes;
        try {
            bytes = new HudMessage.Values(values).encode();
        } catch (WireException over) {
            if (values.size() < 2) {
                throw over;
            }
            int half = values.size() / 2;
            sendValues(player, values.subList(0, half));
            sendValues(player, values.subList(half, values.size()));
            return;
        }
        this.send.accept(player, bytes);
    }

    /** The first column, which a vanilla client sees as the list objective; its text values are left out. */
    private static String scoreColumn(PlayerList card) {
        return card.columns().isEmpty() ? null : card.columns().get(0).id();
    }

    private static String plain(List<PlayerList.Line> lines) {
        return lines.stream().map(PlayerList.Line::plain).collect(Collectors.joining("\n"));
    }
}
