package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.ItemView;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PlayerEntry;
import dev.dryaides.minuit.widget.PlayerListPart;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.client.ClientPlayers;
import dev.dryaides.minuit.form.Image;
import dev.dryaides.minuit.form.Text;
import dev.dryaides.minuit.hud.PlayerList;
import dev.dryaides.minuit.internal.port.Platform;
import dev.dryaides.minuit.wire.HudMessage;
import dev.dryaides.minuit.wire.WireException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

// Fed on the render thread, forgotten when the player leaves.
public final class ServerPlayerList {

    public static final ClientKey<Boolean> KEY = ClientKey.flag("playerList", false, true)
            .askedAs(dev.dryaides.minuit.Feature.PLAYER_LIST, true);

    private static volatile PlayerList card;
    private static volatile Tip tip;
    private static final Map<UUID, Map<String, PlayerList.Value>> VALUES = new ConcurrentHashMap<>();
    private static volatile Runnable changed = () -> {
    };

    private ServerPlayerList() {
    }

    public static void onRequest(Runnable run) {
        changed = run;
    }

    public static void receive(byte[] bytes, Consumer<String> warn) {
        HudMessage message;
        try {
            message = HudMessage.decode(bytes);
        } catch (WireException e) {
            warn.accept("Dropped a broken minuit:hud message: " + e.getMessage());
            return;
        }
        boolean asked = asks();
        if (message instanceof HudMessage.Set set) {
            PlayerList now = set.card();
            for (Map<String, PlayerList.Value> row : VALUES.values()) {
                row.keySet().removeIf(column -> now.column(column) == null);
            }
            card = now;
            tip = build(now, Platform.words());
        } else if (message instanceof HudMessage.Values values) {
            for (PlayerList.Value value : values.values()) {
                VALUES.computeIfAbsent(value.player(), p -> new ConcurrentHashMap<>()).put(value.column(), value);
            }
        } else {
            forget();
        }
        if (asks() != asked) {
            changed.run();
        }
    }

    public static void left() {
        boolean asked = asks();
        forget();
        if (asked) {
            changed.run();
        }
    }

    public static boolean asks() {
        PlayerList now = card;
        return now != null && now.replace();
    }

    public static Tip tip() {
        return tip;
    }

    private static void forget() {
        card = null;
        tip = null;
        VALUES.clear();
    }

    private static Tip build(PlayerList card, Words words) {
        Tip.Builder out = Tip.card().center();
        for (PlayerList.Line line : card.header()) {
            out.line(spans(line, words));
        }
        PlayerListPart rows = new PlayerListPart(ClientPlayers::listed);
        for (PlayerList.Column column : card.columns()) {
            String id = column.id();
            Palette.Role role = role(column.style());
            IconArt icon = column.image() == null ? null : art(column.image());
            rows.stat(icon, p -> cell(p, id, role, words));
        }
        rows.ping();
        out.part(rows);
        for (PlayerList.Line line : card.footer()) {
            out.line(spans(line, words));
        }
        return out.build();
    }

    private static Span cell(PlayerEntry p, String column, Palette.Role role, Words words) {
        Map<String, PlayerList.Value> row = VALUES.get(p.id());
        PlayerList.Value value = row == null ? null : row.get(column);
        if (value == null) {
            return Span.of("", role);
        }
        String text;
        Palette.Role ink = role;
        if (value instanceof PlayerList.Number number) {
            text = Integer.toString(number.value());
        } else {
            Text said = ((PlayerList.Said) value).text();
            text = say(said, words);
            if (said instanceof Text.Tr tr && tr.style() != Text.Style.PLAIN) {
                ink = role(tr.style());
            }
        }
        return Span.of(text, ink);
    }

    private static Span[] spans(PlayerList.Line line, Words words) {
        List<Span> out = new ArrayList<>();
        for (PlayerList.Part part : line.parts()) {
            if (part instanceof PlayerList.Words w) {
                Text.Style style = w.text() instanceof Text.Tr tr ? tr.style() : Text.Style.PLAIN;
                out.add(Span.of(say(w.text(), words), role(style)));
            } else {
                out.add(Span.icon(art(((PlayerList.Icon) part).image())));
            }
        }
        return out.toArray(new Span[0]);
    }

    static Palette.Role role(Text.Style style) {
        return switch (style) {
            case PLAIN -> Palette.Role.TEXT;
            case MUTED -> Palette.Role.TEXT_SOFT;
            case ACCENT -> Palette.Role.ACCENT;
            case WARN -> Palette.Role.WARN;
            case GOOD -> Palette.Role.GOOD;
            case BAD -> Palette.Role.BAD;
        };
    }

    private static IconArt art(Image image) {
        if (image instanceof Image.Item item) {
            return ItemView.of(item.id());
        }
        Image.Sprite sprite = (Image.Sprite) image;
        return SpriteIcon.gui(sprite.id(), sprite.w(), sprite.h());
    }

    private static String say(Text text, Words words) {
        if (text instanceof Text.Lit lit) {
            return lit.text();
        }
        Text.Tr tr = (Text.Tr) text;
        Object[] args = tr.args().stream().map(a -> say(a, words)).toArray();
        String found = words.get(tr.key(), args);
        if (!found.equals(tr.key())) {
            return found;
        }
        try {
            return Fmt.apply(tr.fallback(), args);
        } catch (RuntimeException e) {
            return tr.fallback();
        }
    }
}
