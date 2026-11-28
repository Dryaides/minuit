package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.AsyncImage;
import dev.dryaides.minuit.draw.AtlasIcon;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.draw.SpriteIcon;
import dev.dryaides.minuit.internal.ItemTipLook;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.port.Platform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * The rows of a player list inside a {@link Tip}: each player's head and name, then the columns added in order
 * ({@link #stat}, {@link #text}, {@link #ping}). Rows follow the game's order: list order descending, spectators last, then
 * team name, then name ignoring case; past 20 rows the list wraps into more columns as the game's does. The rows sit centred
 * in a wider Tip.
 *
 * <pre>{@code
 * PlayerListPart players = new PlayerListPart(ClientPlayers::listed)
 *         .stat(IconArt.item("minecraft:skeleton_skull"), 0xFF5555, p -> deaths.getOrDefault(p.id(), 0))
 *         .ping();
 * Tip card = Tip.card().center().line("Online").rule(Tip.RuleStyle.ORNAMENT).part(players).build();
 * }</pre>
 */
@Incubating
public final class PlayerListPart implements TipPart {

    /** The game's rows per column before its list wraps. */
    public static final int ROWS_PER_COLUMN = 20;

    static final int PITCH = 9;
    static final int HEAD = 8;
    static final int CELL_GAP = 6;
    static final int COLUMN_GAP = 5;

    private static final Comparator<PlayerEntry> ORDER = Comparator
            .comparingInt((PlayerEntry p) -> -p.listOrder())
            .thenComparingInt(p -> p.spectator() ? 1 : 0)
            .thenComparing(PlayerEntry::team)
            .thenComparing(PlayerEntry::name, String::compareToIgnoreCase);

    private final Supplier<List<PlayerEntry>> players;
    private final List<Column> columns = new ArrayList<>();
    private List<Row> laid;

    public PlayerListPart(Supplier<List<PlayerEntry>> players) {
        this.players = Objects.requireNonNull(players);
    }

    /** A number per player after {@code icon}, in {@code rgb} (0xRRGGBB), right-aligned: kills, deaths, a score. */
    public PlayerListPart stat(IconArt icon, int rgb, ToIntFunction<PlayerEntry> value) {
        this.columns.add(new Stat(icon, rgb & 0xFFFFFF, Objects.requireNonNull(value)));
        return this;
    }

    /**
     * A value per player after {@code icon} (null: none), right-aligned, in the span's own role or colour: a server's
     * column, where a count and a word may share the column.
     */
    public PlayerListPart stat(IconArt icon, Function<PlayerEntry, Span> value) {
        this.columns.add(new Cell(icon, Objects.requireNonNull(value)));
        return this;
    }

    /** A piece of text per player: a rank, a team tag, a state. */
    public PlayerListPart text(Function<PlayerEntry, Span> value) {
        this.columns.add(new Text(Objects.requireNonNull(value)));
        return this;
    }

    PlayerListPart score(Function<PlayerEntry, List<Span>> value) {
        this.columns.add(new Score(Objects.requireNonNull(value)));
        return this;
    }

    PlayerListPart hearts(ToIntFunction<PlayerEntry> value) {
        this.columns.add(new HeartsColumn(Objects.requireNonNull(value)));
        return this;
    }

    /** The latency as the game's own bars, the icons its player list draws; untinted, at the game's 10 by 8. */
    public PlayerListPart ping() {
        this.columns.add(new Ping(GAME_PING));
        return this;
    }

    /**
     * The latency as your own art: {@code levels[0]} while unmeasured, then {@code levels[1]} (1000 ms and more) to
     * {@code levels[5]} (under 150 ms), by {@link #pingLevel}.
     */
    @Incubating
    public PlayerListPart ping(IconArt... levels) {
        if (levels.length != 6) {
            throw new IllegalArgumentException("ping takes 6 arts, unmeasured then levels 1 to 5, got " + levels.length);
        }
        this.columns.add(new Ping(levels.clone()));
        return this;
    }

    /** How many players the list shows now. */
    public int count() {
        return this.players.get().size();
    }

    /**
     * The game's latency level for {@code latencyMs}: 5 under 150 ms, 4 under 300, 3 under 600, 2 under 1000, 1 from
     * there, 0 while unmeasured (negative).
     */
    public static int pingLevel(int latencyMs) {
        if (latencyMs < 0) {
            return 0;
        }
        return latencyMs < 150 ? 5 : latencyMs < 300 ? 4 : latencyMs < 600 ? 3 : latencyMs < 1000 ? 2 : 1;
    }

    private static final String ICONS = "minecraft:textures/gui/icons.png";

    /**
     * The game's ping icons: GUI sprites from 1.20.2, before that the 10 by 8 cells of icons.png that its
     * renderPingIcon cuts, five bars at v 176 down to one at v 208, unmeasured at v 216.
     */
    private static final IconArt[] GAME_PING = {
            gamePing("icon/ping_unknown", 216),
            gamePing("icon/ping_1", 208),
            gamePing("icon/ping_2", 200),
            gamePing("icon/ping_3", 192),
            gamePing("icon/ping_4", 184),
            gamePing("icon/ping_5", 176)};

    private static IconArt gamePing(String sprite, int v) {
        return SpriteIcon.gui("minecraft:" + sprite, 10, 8).orElse(new AtlasIcon(ICONS, 0, v, 10, 8, 256, 256));
    }

    static int rowsFor(int count) {
        int columns = 1;
        int rows = count;
        while (rows > ROWS_PER_COLUMN) {
            columns++;
            rows = (count + columns - 1) / columns;
        }
        return rows;
    }

    @Override
    public int width(Draw d) {
        List<Row> rows = layout();
        if (rows.isEmpty()) {
            return 0;
        }
        int perColumn = rowsFor(rows.size());
        int lists = (rows.size() + perColumn - 1) / perColumn;
        return lists * rowWidth(d, rows) + (lists - 1) * COLUMN_GAP;
    }

    @Override
    public int height(Draw d) {
        List<Row> rows = layout();
        return rows.isEmpty() ? 0 : rowsFor(rows.size()) * PITCH - 1;
    }

    @Override
    public void draw(Draw d, int x, int y, int w, TipInk ink) {
        List<Row> rows = this.laid != null ? this.laid : layout();
        if (rows.isEmpty()) {
            return;
        }
        int perColumn = rowsFor(rows.size());
        int nameW = nameWidth(d, rows);
        int[] cellW = cellWidths(d, rows);
        int rowW = rowWidth(nameW, cellW);
        int lists = (rows.size() + perColumn - 1) / perColumn;
        x += Math.max(0, (w - (lists * rowW + (lists - 1) * COLUMN_GAP)) / 2);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int rx = x + i / perColumn * (rowW + COLUMN_GAP);
            int ry = y + i % perColumn * PITCH;
            head(d, ink, row.entry().skin(), rx, ry);
            Span name = row.entry().displayName();
            drawSpan(d, ink, row.entry().spectator() ? name.dim().italic() : name, rx + HEAD + 1, ry);
            int cx = rx + HEAD + 1 + nameW;
            for (int c = 0; c < this.columns.size(); c++) {
                cx += CELL_GAP;
                this.columns.get(c).draw(d, ink, row.cells().get(c), cx, ry, cellW[c]);
                cx += cellW[c];
            }
        }
    }

    /**
     * Equal while the rows it last laid out are the rows it would lay out now, so a card holding it measures again
     * when a player joins or a value changes, though the Tip and this part are the same objects.
     */
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof PlayerListPart other) || other.players != this.players
                || !other.columns.equals(this.columns)) {
            return false;
        }
        return Objects.equals(this.laid, other.rows());
    }

    @Override
    public int hashCode() {
        return 31 * System.identityHashCode(this.players) + this.columns.hashCode();
    }

    private List<Row> layout() {
        this.laid = rows();
        return this.laid;
    }

    private List<Row> rows() {
        List<PlayerEntry> sorted = new ArrayList<>(this.players.get());
        sorted.sort(ORDER);
        List<Row> out = new ArrayList<>(sorted.size());
        Set<UUID> present = new HashSet<>();
        for (PlayerEntry p : sorted) {
            present.add(p.id());
            List<Object> cells = new ArrayList<>(this.columns.size());
            for (Column c : this.columns) {
                cells.add(c.value(p));
            }
            out.add(new Row(p, cells));
        }
        for (Column c : this.columns) {
            if (c instanceof HeartsColumn h) {
                h.states().keySet().retainAll(present);
            }
        }
        return out;
    }

    private int rowWidth(Draw d, List<Row> rows) {
        return rowWidth(nameWidth(d, rows), cellWidths(d, rows));
    }

    private static int rowWidth(int nameW, int[] cellW) {
        int w = HEAD + 1 + nameW;
        for (int c : cellW) {
            w += CELL_GAP + c;
        }
        return w;
    }

    private static int nameWidth(Draw d, List<Row> rows) {
        int w = 0;
        for (Row r : rows) {
            Span name = r.entry().displayName();
            w = Math.max(w, spanWidth(d, r.entry().spectator() ? name.italic() : name));
        }
        return w;
    }

    private int[] cellWidths(Draw d, List<Row> rows) {
        int[] w = new int[this.columns.size()];
        for (Row r : rows) {
            for (int c = 0; c < w.length; c++) {
                w[c] = Math.max(w[c], this.columns.get(c).width(d, r.cells().get(c)));
            }
        }
        return w;
    }

    private static void head(Draw d, TipInk ink, AsyncImage skin, int x, int y) {
        if (skin != null && skin.state() == AsyncImage.State.READY && skin.texture() != null) {
            PlayerHeadComponent.draw(d, null, skin, x, y, HEAD);
            return;
        }
        d.fill(x, y, x + HEAD, y + HEAD, ink.get(Palette.Role.WELL));
        Shapes.ring(d, x, y, HEAD, HEAD, 0, ink.get(Palette.Role.WELL_EDGE));
    }

    static int spanWidth(Draw d, Span s) {
        return s.isIcon() ? TipLayout.INLINE_ICON : d.styledWidth(s.text(), s.style());
    }

    private static void drawSpan(Draw d, TipInk ink, Span s, int x, int y) {
        int color = colour(ink, s);
        if (s.isIcon()) {
            IconArt art = s.icon() instanceof PlacedIcon ? s.icon() : new PlacedIcon(s.icon(), TipLayout.INLINE_ICON);
            art.draw(d, x, y, color, s.dimmed() ? 0.55F : 1F);
        } else {
            d.styled(s.text(), x, y, color, s.style());
        }
    }

    private static int colour(TipInk ink, Span s) {
        if (s.role() != null) {
            return ink.get(s.role());
        }
        return rgbInk(ink, s.rgb() & 0xFFFFFF);
    }

    private static int rgbInk(TipInk ink, int rgb) {
        return ink instanceof ItemTipLook look ? look.inkOf(rgb) : 0xFF000000 | rgb;
    }

    private record Row(PlayerEntry entry, List<Object> cells) {
    }

    private sealed interface Column permits Stat, Cell, Text, Score, HeartsColumn, Ping {

        Object value(PlayerEntry p);

        int width(Draw d, Object value);

        void draw(Draw d, TipInk ink, Object value, int x, int y, int w);
    }

    private record Stat(IconArt icon, int rgb, ToIntFunction<PlayerEntry> fn) implements Column {

        @Override
        public Object value(PlayerEntry p) {
            return Integer.toString(this.fn.applyAsInt(p));
        }

        @Override
        public int width(Draw d, Object value) {
            return TipLayout.INLINE_ICON + 1 + d.width((String) value);
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            int color = rgbInk(ink, this.rgb);
            new PlacedIcon(this.icon, TipLayout.INLINE_ICON).draw(d, x, y, color, 1F);
            String text = (String) value;
            d.text(text, x + w - d.width(text), y, color);
        }
    }

    private record Cell(IconArt icon, Function<PlayerEntry, Span> fn) implements Column {

        @Override
        public Object value(PlayerEntry p) {
            Span s = this.fn.apply(p);
            return s != null && !s.isIcon() ? s : Span.of("", Palette.Role.TEXT);
        }

        @Override
        public int width(Draw d, Object value) {
            return (this.icon == null ? 0 : TipLayout.INLINE_ICON + 1) + spanWidth(d, (Span) value);
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            Span s = (Span) value;
            int color = colour(ink, s);
            if (this.icon != null) {
                new PlacedIcon(this.icon, TipLayout.INLINE_ICON).draw(d, x, y, color, 1F);
            }
            d.styled(s.text(), x + w - spanWidth(d, s), y, color, s.style());
        }
    }

    private record Text(Function<PlayerEntry, Span> fn) implements Column {

        @Override
        public Object value(PlayerEntry p) {
            Span s = this.fn.apply(p);
            return s != null ? s : Span.of("", Palette.Role.TEXT);
        }

        @Override
        public int width(Draw d, Object value) {
            return spanWidth(d, (Span) value);
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            drawSpan(d, ink, (Span) value, x, y);
        }
    }

    private record Score(Function<PlayerEntry, List<Span>> fn) implements Column {

        @Override
        public Object value(PlayerEntry p) {
            if (p.spectator()) {
                return List.<Span>of();
            }
            List<Span> runs = this.fn.apply(p);
            return runs != null ? runs : List.<Span>of();
        }

        @Override
        public int width(Draw d, Object value) {
            int w = 0;
            for (Object s : (List<?>) value) {
                w += spanWidth(d, (Span) s);
            }
            return w;
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            int at = x + w - width(d, value);
            for (Object o : (List<?>) value) {
                Span s = (Span) o;
                drawSpan(d, ink, s, at, y);
                at += spanWidth(d, s);
            }
        }
    }

    /**
     * The game's hearts for one list score, as PlayerTabOverlay draws them: a container per two points of
     * max(score, displayed, 20), nothing while both are 0, the lost hearts in white up to {@code displayed} on the
     * blinking frames, full and half hearts over them (golden past the tenth), 9 px apart at most, squeezed into the
     * game's 90 px column less 4; at 3 px or less the score shows as half its value in text instead, "7.5hp" when that
     * fits the 90 px column, else the bare number.
     *
     * @param full whole hearts; the half heart, if any, follows them
     * @param displayed the score the hearts catch up from, {@link HealthState#displayed}
     */
    record Hearts(int score, int containers, int full, boolean half, int step, int displayed, boolean blinking) {

        static final int SIZE = 9;
        private static final int COLUMN = 90;
        private static final int SPAN = COLUMN - 4;
        private static final String HP = "multiplayer.player.list.hp";

        static Hearts of(int score) {
            return of(score, score, false);
        }

        static Hearts of(int score, int displayed, boolean blinking) {
            int s = Math.max(score, 0);
            int shown = Math.max(displayed, 0);
            int containers = Math.max(Math.max(s, shown), 20) / 2;
            int step = (int) Math.floor(Math.min((float) SPAN / containers, (float) SIZE));
            return new Hearts(s, containers, s / 2, s % 2 == 1, step, shown, blinking);
        }

        boolean empty() {
            return this.score == 0 && this.displayed == 0;
        }

        boolean asText() {
            return this.step <= 3;
        }

        String text(Draw d, Words words) {
            String number = Float.toString(this.score / 2F);
            String hp = words == null ? null : words.get(HP, number);
            if (hp == null || hp.equals(HP)) {
                hp = number + "hp";
            }
            String shown = d.width(hp) <= COLUMN ? hp : number;
            logCellText(shown);
            return shown;
        }

        private static final int SEEN_MAX = 64;
        private static final Map<String, Boolean> SEEN = new java.util.LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                return size() > SEEN_MAX;
            }
        };

        private static void logCellText(String text) {
            if (SEEN.put(text, Boolean.TRUE) == null) {
                dev.dryaides.minuit.internal.GameLog.info("minuit: list cell text " + text);
            }
        }

        int textRgb() {
            float pct = Math.max(0F, Math.min(1F, this.score / 20F));
            return (int) ((1F - pct) * 255F) << 16 | (int) (pct * 255F) << 8;
        }

        int slots() {
            return Math.max(this.containers, (Math.max(this.score, this.displayed) + 1) / 2);
        }
    }

    /**
     * PlayerTabOverlay.HealthState as plain data: a change of score blinks the hearts for 20 ticks on a loss and 10 on
     * a gain, lit 3 ticks out of 6, and the hearts drawn behind the score stay at the old value until 20 ticks after
     * the last change.
     */
    record HealthState(int last, int displayed, long changedAt, long blinkUntil) {

        static final long SETTLE = 20;
        static final long LOSS_BLINK = 20;
        static final long GAIN_BLINK = 10;

        static HealthState of(int score) {
            return new HealthState(score, score, 0, 0);
        }

        HealthState at(int score, long tick) {
            long changed = this.changedAt;
            long until = this.blinkUntil;
            if (score != this.last) {
                until = tick + (score < this.last ? LOSS_BLINK : GAIN_BLINK);
                changed = tick;
            }
            return new HealthState(score, tick - changed > SETTLE ? score : this.displayed, changed, until);
        }

        boolean blinking(long tick) {
            return this.blinkUntil > tick && (this.blinkUntil - tick) % 6 >= 3;
        }
    }

    private static final IconArt HEART_CONTAINER = heart("container", 16);
    private static final IconArt HEART_CONTAINER_BLINK = heart("container_blinking", 25);
    private static final IconArt HEART_WHITE_FULL = heart("full_blinking", 70);
    private static final IconArt HEART_WHITE_HALF = heart("half_blinking", 79);
    private static final IconArt HEART_FULL = heart("full", 52);
    private static final IconArt HEART_HALF = heart("half", 61);
    private static final IconArt HEART_GOLD_FULL = heart("absorbing_full_blinking", 160);
    private static final IconArt HEART_GOLD_HALF = heart("absorbing_half_blinking", 169);

    private static IconArt heart(String sprite, int u) {
        return SpriteIcon.gui("minecraft:hud/heart/" + sprite, Hearts.SIZE, Hearts.SIZE)
                .orElse(new AtlasIcon(ICONS, u, 0, Hearts.SIZE, Hearts.SIZE, 256, 256));
    }

    private static final GuiTicks GUI_TICKS = new GuiTicks();

    private static long guiTick() {
        return GUI_TICKS.now();
    }

    /**
     * The game's gui tick, 20 a second: counted on the host clock, and held while the game is paused, as the game's
     * own gui ticks are.
     */
    static final class GuiTicks {

        private long lastMs = Long.MIN_VALUE;
        private long ms;

        synchronized long now() {
            long wall = HostState.clock().getAsLong();
            if (this.lastMs != Long.MIN_VALUE && !HostState.paused()) {
                this.ms += Math.max(0, wall - this.lastMs);
            }
            this.lastMs = wall;
            return this.ms / 50;
        }
    }

    private record HeartsColumn(ToIntFunction<PlayerEntry> fn, Map<UUID, HealthState> states) implements Column {

        HeartsColumn(ToIntFunction<PlayerEntry> fn) {
            this(fn, new HashMap<>());
        }

        @Override
        public Object value(PlayerEntry p) {
            if (p.spectator()) {
                return Hearts.of(0);
            }
            int score = this.fn.applyAsInt(p);
            long tick = guiTick();
            HealthState state = this.states.computeIfAbsent(p.id(), id -> HealthState.of(score)).at(score, tick);
            this.states.put(p.id(), state);
            return Hearts.of(score, state.displayed(), state.blinking(tick));
        }

        @Override
        public int width(Draw d, Object value) {
            Hearts h = (Hearts) value;
            if (h.empty()) {
                return 0;
            }
            return h.asText() ? d.width(h.text(d, Platform.words())) : (h.slots() - 1) * h.step() + Hearts.SIZE;
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            Hearts h = (Hearts) value;
            if (h.empty()) {
                return;
            }
            if (h.asText()) {
                String text = h.text(d, Platform.words());
                d.text(text, x + (w - d.width(text)) / 2, y, rgbInk(ink, h.textRgb()));
                return;
            }
            IconArt container = h.blinking() ? HEART_CONTAINER_BLINK : HEART_CONTAINER;
            for (int i = 0; i < h.slots(); i++) {
                int at = x + i * h.step();
                container.draw(d, at, y, 0xFFFFFFFF, 1F);
                if (h.blinking()) {
                    if (i * 2 + 1 < h.displayed()) {
                        HEART_WHITE_FULL.draw(d, at, y, 0xFFFFFFFF, 1F);
                    } else if (i * 2 + 1 == h.displayed()) {
                        HEART_WHITE_HALF.draw(d, at, y, 0xFFFFFFFF, 1F);
                    }
                }
                if (i * 2 + 1 < h.score()) {
                    (i >= 10 ? HEART_GOLD_FULL : HEART_FULL).draw(d, at, y, 0xFFFFFFFF, 1F);
                } else if (i * 2 + 1 == h.score()) {
                    (i >= 10 ? HEART_GOLD_HALF : HEART_HALF).draw(d, at, y, 0xFFFFFFFF, 1F);
                }
            }
        }
    }

    private record Ping(IconArt[] levels) implements Column {

        @Override
        public Object value(PlayerEntry p) {
            return pingLevel(p.latency());
        }

        @Override
        public int width(Draw d, Object value) {
            IconArt art = this.levels[(Integer) value];
            return Math.round(art.width() * fit(art));
        }

        @Override
        public void draw(Draw d, TipInk ink, Object value, int x, int y, int w) {
            IconArt art = this.levels[(Integer) value];
            float s = fit(art);
            int top = y + (TipLayout.INLINE_ICON - Math.round(art.height() * s)) / 2;
            if (s == 1F) {
                art.draw(d, x, top, 0xFFFFFFFF, 1F);
            } else {
                d.push(x, top, s);
                art.draw(d, 0, 0, 0xFFFFFFFF, 1F);
                d.pop();
            }
        }

        private static float fit(IconArt art) {
            return art.height() > TipLayout.INLINE_ICON ? (float) TipLayout.INLINE_ICON / art.height() : 1F;
        }
    }
}
