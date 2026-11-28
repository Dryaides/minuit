package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.widget.BaseComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.widget.FullScreen;
import dev.dryaides.minuit.widget.FullScreenPanel;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.Setting;
import dev.dryaides.minuit.widget.SettingsModel;
import dev.dryaides.minuit.widget.SettingsPanel;
import dev.dryaides.minuit.widget.StackComponent;
import dev.dryaides.minuit.widget.TextComponent;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.client.WorldAnchor;
import dev.dryaides.minuit.client.WorldTag;
import dev.dryaides.minuit.client.WorldTags;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Card;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Stage;

import java.util.List;

public final class ScreenScenes {

    public static final String FRAMED = "fullscreen/framed";
    public static final String EDGE = "fullscreen/edge";
    public static final String BARS = "fullscreen/bars";
    public static final String BUTTONS = "button/fill";
    public static final String TAGS = "worldtag/near";

    /**
     * The block the tags sit around: a flat world's spawn column, three blocks south of a player standing at
     * 0.5 -60 0.5. The demo has no player position to read, so the place is fixed.
     */
    public static final int TX = 0;
    public static final int TY = -60;
    public static final int TZ = 3;

    private static final String MOD = "minuit";
    private static final List<String> TAG_IDS = List.of("demo/price", "demo/label", "demo/behind",
            "demo/plate0", "demo/plate1", "demo/plate2", "demo/panel");
    private static SettingsModel model;
    private static boolean tagsPlaced;

    private ScreenScenes() {
    }

    static void log(String line) {
        dev.dryaides.minuit.internal.GameLog.info("minuit demo: " + line);
    }

    public static PanelComponent fullScreen(String place, Words words, Theme theme, int w, int h, Runnable back,
                                            Runnable close) {
        PanelComponent panel = switch (place) {
            case FRAMED -> settings(FullScreen.Mode.FRAMED, words, theme, w, h, back, close);
            case EDGE -> settings(FullScreen.Mode.EDGE_TO_EDGE, words, theme, w, h, back, close);
            case BARS -> new BarsOnly(theme, words, w, h, back);
            default -> null;
        };
        if (panel != null) {
            log("opened " + place + " " + w + "x" + h);
        }
        return panel;
    }

    private static <T> Setting<T> setting(SettingsModel m, String id, T initial) {
        Object[] value = {initial};
        @SuppressWarnings("unchecked")
        Setting<T> s = Setting.of(id, initial, () -> (T) value[0], v -> value[0] = v);
        return m.add(s);
    }

    private static SettingsModel model() {
        if (model == null) {
            SettingsModel m = new SettingsModel();
            setting(m, "particles", true);
            setting(m, "volume", 0.8F);
            setting(m, "distance", 8);
            setting(m, "quality", 1);
            setting(m, "sync", false);
            setting(m, "names", true);
            setting(m, "scale", 2);
            setting(m, "hints", true);
            setting(m, "mist", false);
            setting(m, "haze", true);
            setting(m, "relief", 2);
            setting(m, "dust", true);
            setting(m, "glow", false);
            setting(m, "name", "Alex");
            m.onChange(() -> log("settings changed " + m.changesSinceBegin()));
            m.begin();
            model = m;
        }
        return model;
    }

    @SuppressWarnings("unchecked")
    private static <T> Setting<T> get(SettingsModel m, String id) {
        for (Setting<?> s : m.settings()) {
            if (s.id().equals(id)) {
                return (Setting<T>) s;
            }
        }
        throw new IllegalArgumentException(id);
    }

    private static SettingsPanel settings(FullScreen.Mode mode, Words words, Theme theme, int w, int h, Runnable back,
                                          Runnable close) {
        SettingsModel m = model();
        Setting<Float> volume = get(m, "volume");
        Setting<Integer> distance = get(m, "distance");
        SettingsPanel p = SettingsPanel.fullScreen(mode, theme, words, w, h, m, "Settings", close, back)
                .railHeading("GAME")
                .tab("general", Icon.WRENCH, "General")
                .group("World")
                .toggle(get(m, "particles"), "Particles", "Smoke and sparks around machines")
                .slider(volume, "Volume", "Of this mod's sounds", 0F, 1F, 0.05F,
                        v -> Math.round(v * 100) + " %")
                .slider(distance, "View distance", "Chunks", 2, 16, 1, v -> v + " chunks")
                .dropdown(get(m, "quality"), "Quality", "How much detail is drawn", List.of("Low", "Medium", "High",
                        "Ultra"))
                .toggle(get(m, "sync"), "Server sync", "Needs a server that has the mod").enabledWhen(() -> false)
                .group("Players")
                .toggle(get(m, "names"), "Show names", "Over each player")
                .text(get(m, "name"), "Display name", "What others see")
                .railHeading("MORE")
                .tab("display", Icon.PALETTE, "Display")
                .choice(get(m, "scale"), "Icon size", "In the lists", "Small", "Medium", "Large")
                .toggle(get(m, "hints"), "Key hints", "At the bottom of full screens");
        if (mode == FullScreen.Mode.EDGE_TO_EDGE) {
            p.group("Two columns")
                    .toggle(get(m, "mist"), "Mist", "Left column")
                    .toggle(get(m, "haze"), "Haze", "Right column")
                    .choice(get(m, "relief"), "Relief", "This row spans both columns", "Off", "Low", "High")
                    .spanColumns()
                    .toggle(get(m, "dust"), "Dust", "Left column")
                    .toggle(get(m, "glow"), "Glow", "Right column");
        }
        return p.hint("{Esc}", "Close")
                .hint("{Ctrl}+{F}", "Search")
                .hint("{Tab}", "Next setting");
    }

    static final class BarsOnly extends FullScreenPanel {
        BarsOnly(Theme theme, Words words, int w, int h, Runnable back) {
            super(FullScreen.Mode.EDGE_TO_EDGE, theme, words, w, h);
            title("Bars only");
            look(FullScreen.Look.NONE.barsOnly());
            addBack(back);
            hint("{Esc}", "Close");
        }
    }

    static final class Download extends ButtonComponent {
        private int ticks;

        Download(Box box) {
            super(box, "Download", () -> { });
            progress(0F);
        }

        @Override
        public void tick() {
            super.tick();
            if (this.ticks > 100) {
                return;
            }
            this.ticks++;
            if (this.ticks < 100) {
                progress(this.ticks / 100F);
            } else {
                done("Installed", 0);
                log("fill done");
            }
        }
    }

    static Stage buttons(String id, Theme t) {
        Card c = new Card(t, 200, 128);
        c.put(new Download(c.place(10, 8, 88, 20)));
        c.put(new ButtonComponent(c.place(102, 8, 88, 20), "Refresh", () -> { }).busy(true));
        c.put(new ButtonComponent(c.place(10, 34, 88, 20), "Update", () -> { }).done("Up to date", 0));
        c.put(new ButtonComponent(c.place(102, 34, 88, 20), "Upload", () -> { }).failed("Upload failed"));
        c.put(new ButtonComponent(c.place(10, 64, 180, 20), "Hold to delete", () -> log("hold confirmed"))
                .role(ButtonComponent.Role.DESTRUCTIVE).holdToConfirm(1500));
        c.put(new ButtonComponent(c.place(10, 94, 180, 20), "Publish", () -> log("disabled button ran"))
                .disabled(true, "Sign in to publish"));
        return new Stage(id, t, c.cw + 2 * SiteScenes.PAD, c.ch + 2 * SiteScenes.PAD, 0, 0, -100, -100, 6).panel(c);
    }

    static Stage tagsCard(String id, Theme t) {
        Card c = new SiteScenes.Titled(t, 82, "Tags in the world", "Three tags, three plates and a panel south of spawn.",
                "Close to see them.", "Any other scene clears them.");
        return new Stage(id, t, c.cw + 2 * SiteScenes.PAD, c.ch + 2 * SiteScenes.PAD, 0, 0, -100, -100, 6).panel(c);
    }

    public static void tags(boolean on) {
        if (!on) {
            if (tagsPlaced) {
                TAG_IDS.forEach(id -> WorldTags.remove(MOD, id));
                tagsPlaced = false;
                log("world tags removed");
            }
            return;
        }
        String[] price = {"12 emeralds"};
        WorldTags.add(new WorldTag(MOD, "demo/price", WorldAnchor.face(TX, TY, TZ, WorldAnchor.Face.NORTH), 80, 16,
                (d, theme, box, aimed) -> plate(d, theme, box, price[0], aimed)))
                .hint("Buy")
                .onClick(click -> {
                    price[0] = "Sold";
                    log("price tag clicked " + (click.use() ? "use" : "attack"));
                    return true;
                });
        WorldTags.add(new WorldTag(MOD, "demo/label", WorldAnchor.point(TX - 2.5, TY + 1.8, TZ + 1.5), 84, 16,
                (d, theme, box, aimed) -> plate(d, theme, box, "Over a point", aimed)));
        WorldTags.add(new WorldTag(MOD, "demo/behind", WorldAnchor.point(TX + 2.5, TY + 0.5, TZ + 3.5), 84, 16,
                (d, theme, box, aimed) -> plate(d, theme, box, "Seen through", aimed)))
                .seeThrough(true);
        for (int i = 0; i < 3; i++) {
            int column = i;
            WorldTags.add(new WorldTag(MOD, "demo/plate" + i,
                    WorldAnchor.face(TX + 2 + i, TY, TZ, WorldAnchor.Face.NORTH).lift(0.01), 16, 16,
                    (d, theme, box, aimed) -> lock(d, theme, box, aimed)))
                    .mode(WorldTag.Mode.SURFACE)
                    .worldWidth(0.32)
                    .hint("Unlock\n" + (12 + 4 * i) + " emeralds")
                    .hideWhileSneaking(true)
                    .onClick(click -> {
                        log("plate clicked " + column + " " + (click.use() ? "use" : "attack"));
                        return true;
                    });
        }
        WorldTags.add(new WorldTag(MOD, "demo/panel",
                WorldAnchor.face(TX - 3, TY, TZ, WorldAnchor.Face.NORTH).at(0.5, 0.85).lift(0.01), surfacePanel(0, 0)))
                .mode(WorldTag.Mode.SURFACE)
                .worldWidth(2)
                .range(10);
        tagsPlaced = true;
        log("world tags placed 7");
    }

    public static BaseComponent surfacePanel(int x, int y) {
        int[] stock = {5};
        StackComponent panel = new StackComponent(new Box("panel", x, y, 120, 100)).padding(6).gap(4);
        TextComponent title = panel.add(new TextComponent(new Box("title", 0, 0, 108, 10), "Stock: 5"));
        ListComponent<String> list = panel.add(new ListComponent<String>(new Box("list", 0, 0, 108, 46), 12,
                (d, theme, item, row, hovered, selected) -> d.text(item, row.x() + 4, row.y() + 2,
                        hovered ? theme.palette().primary() : theme.palette().text()),
                item -> log("panel row clicked " + item)));
        list.setItems(List.of("Oak planks", "Stone bricks", "Glass", "Torches", "Lanterns", "Bookshelves",
                "Chests", "Ladders"));
        StackComponent row = panel.add(new StackComponent(new Box("row", 0, 0, 108, 20)).vertical(false).gap(4));
        row.add(new ButtonComponent(new Box("buy", 0, 0, 52, 20), "Buy", () -> {
            stock[0]++;
            title.text("Stock: " + stock[0]);
            log("panel buy " + stock[0]);
        }));
        row.add(new ButtonComponent(new Box("sell", 0, 0, 52, 20), "Sell", () -> {
            stock[0] = Math.max(0, stock[0] - 1);
            title.text("Stock: " + stock[0]);
            log("panel sell " + stock[0]);
        }));
        return panel;
    }

    private static void lock(Draw d, Theme theme, Box box, boolean aimed) {
        IconArt art = theme.mark(Icon.LOCK);
        Palette p = theme.palette();
        art.draw(d, box.x() + (box.w() - art.width()) / 2, box.y() + (box.h() - art.height()) / 2,
                aimed ? p.primary() : p.raisedText(), 1F);
    }

    private static void plate(Draw d, Theme theme, Box box, String text, boolean aimed) {
        Palette p = theme.palette();
        theme.frame().panel(d, p, box.x(), box.y(), box.w(), box.h());
        d.textIn(text, new Box("text", box.x() + 4, box.y(), box.w() - 8, box.h()), aimed ? p.primary() : p.text());
    }
}
