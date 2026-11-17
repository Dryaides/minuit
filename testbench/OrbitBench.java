import dev.dryaides.minuit.AttitudeComponent;
import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.ChartComponent;
import dev.dryaides.minuit.DonutChartComponent;
import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.DescriptionListComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.FrameStyle;
import dev.dryaides.minuit.FullScreen;
import dev.dryaides.minuit.FullScreenPanel;
import dev.dryaides.minuit.HudAnchor;
import dev.dryaides.minuit.HudBar;
import dev.dryaides.minuit.HudKeyHints;
import dev.dryaides.minuit.HudLayer;
import dev.dryaides.minuit.HudPanel;
import dev.dryaides.minuit.HudTitle;
import dev.dryaides.minuit.HudWidget;
import dev.dryaides.minuit.NumberFieldComponent;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.PanelComponent;
import dev.dryaides.minuit.SeriesPalette;
import dev.dryaides.minuit.Shapes;
import dev.dryaides.minuit.StatComponent;
import dev.dryaides.minuit.StepsComponent;
import dev.dryaides.minuit.Theme;
import dev.dryaides.minuit.ThemeChoice;
import dev.dryaides.minuit.ThemeFamily;
import dev.dryaides.minuit.Themes;
import dev.dryaides.minuit.VanillaHud;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.ThemeFiles;
import dev.dryaides.minuit.internal.showcase.McScenes;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The Orbit family over space, with no game: a flight HUD, a navigation console and a sheet of every part state,
 * each over a black sky with a bright planet limb, in each of the family's chromas. Run from the repository root
 * after run.sh compiled the benches:
 *
 * <pre>
 *   java -cp "build/testbench;$CP;$MC" OrbitBench build/testbench-shots/orbit
 * </pre>
 *
 * It writes {@code hud-<chroma>.png}, {@code console-<chroma>.png}, {@code parts-<chroma>.png} and
 * {@code charts-<chroma>.png}.
 */
public final class OrbitBench {

    static final int W = 427;
    static final int H = 240;
    static final Words WORDS = (key, args) -> key;
    static final Path THEMES = Path.of("core/src/main/resources/assets/minuit/minuit");
    static long now = 10_000;

    private OrbitBench() {
    }

    public static void main(String[] args) throws IOException {
        List<String> problems = new ArrayList<>();
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(THEMES, "minuit"), problems::add));
        dev.dryaides.minuit.ItemLookup.plugIn(McScenes.LOOKUP);
        HostState.clock(() -> now);
        File out = new File(args.length > 0 ? args[0] : "build/testbench-shots/orbit");
        out.mkdirs();
        BenchMock.McFont font = new BenchMock.McFont();
        ThemeFamily family = Themes.family(null, "orbit");
        for (String chromaId : List.of("sunside", "nightside")) {
            Palette p = family.chroma(chromaId).palette(ThemeChoice.Variant.DARK);
            Theme theme = new Theme("orbitbench", p, family.frame());
            int[] series = ThemeFiles.series(p);
            hud(font, theme, new File(out, "hud-" + chromaId + ".png"));
            console(font, theme, series, new File(out, "console-" + chromaId + ".png"));
            parts(font, theme, new File(out, "parts-" + chromaId + ".png"));
            charts(font, theme, new File(out, "charts-" + chromaId + ".png"));
        }
        problems.forEach(System.out::println);
        System.out.println("wrote " + out.getAbsolutePath());
    }

    // --- the world behind -----------------------------------------------------------------------

    /** The limb: a circle far below the screen, so it arcs from y 170 at the edges to 140 in the middle. */
    static int limbY(int x) {
        double cx = W / 2.0;
        double r = 760;
        double dx = x + 0.5 - cx;
        return (int) Math.round(900 - Math.sqrt(r * r - dx * dx));
    }

    /** A black sky with stars over a sunlit planet: a bright limb, ocean, and white cloud under the lower HUD. */
    static void space(Draw d) {
        d.fill(0, 0, W, H, 0xFF020306);
        long seed = 7;
        for (int i = 0; i < 160; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x = (int) ((seed >>> 33) % W);
            int y = (int) ((seed >>> 17) % H);
            int a = 0x50 + (int) ((seed >>> 9) % 0xB0);
            if (y < limbY(x) - 5) {
                d.fill(x, y, x + 1, y + 1, a << 24 | 0xF2F4FF);
            }
        }
        for (int x = 0; x < W; x++) {
            int ly = limbY(x);
            d.fill(x, ly - 5, x + 1, ly - 2, 0xFF16336A);
            d.fill(x, ly - 2, x + 1, ly, 0xFF9CCBFF);
            d.fill(x, ly, x + 1, ly + 2, 0xFFEAF5FF);
            d.fill(x, ly + 2, x + 1, H, 0xFF2F68B0);
        }
        seed = 11;
        for (int k = 0; k < 46; k++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x0 = (int) ((seed >>> 33) % W);
            int y0 = 146 + (int) ((seed >>> 20) % 94);
            int len = 18 + (int) ((seed >>> 12) % 80);
            int rows = 2 + (int) ((seed >>> 40) % 4);
            int ink = (seed >>> 50 & 1) == 0 ? 0xFFE6EEF6 : 0xFFC9D8E8;
            for (int r = 0; r < rows; r++) {
                int from = x0 + r;
                int to = Math.min(W, x0 + len - r);
                for (int x = from; x < to; x++) {
                    if (y0 + r > limbY(x) + 2 && y0 + r < H) {
                        d.fill(x, y0 + r, x + 1, y0 + r + 1, ink);
                    }
                }
            }
        }
        // A wide cloud deck bottom left, under the key hints: the brightest ground a HUD sits on.
        for (int y = 196; y < H; y++) {
            int right = 150 + (y - 196) * 2;
            d.fill(0, y, Math.min(W, right), y + 1, 0xFFEFF4FA);
        }
    }

    // --- the flight HUD ---------------------------------------------------------------------------

    static void hud(BenchMock.McFont font, Theme theme, File file) {
        Palette p = theme.palette();
        HudLayer layer = new HudLayer().themes(id -> theme);
        // Telemetry and the folded key help share the top-left corner, stacked in the order they are added.
        layer.add(new HudPanel("orbitbench", "flight", HudAnchor.TOP_LEFT, 6).title("Helm")
                .line(0, "Altitude  1840 m").line(1, "Vertical  +12.4 m/s").line(2, "Speed  2214.6 m/s")
                .line(3, "Gyro  HOLD").line(4, "Target  812 m east").line(5, "Burn in  00:42").lineColor(5, p.warn()));
        layer.add(new HudBar("orbitbench", "throttle", HudAnchor.BOTTOM_CENTER, 120).label("Throttle").text("64%")
                .value(0.64F));
        layer.add(new HudKeyHints("orbitbench", "keys", HudAnchor.TOP_LEFT, 1).line(0, "{H} keys  {R} release"));
        layer.add(new HudWidget<>("orbitbench", "horizon", HudAnchor.MIDDLE_RIGHT,
                new AttitudeComponent(new Box("horizon", 0, 0, 56, 56)).attitude(4F, -12F)
                        .colors(attitudeSky(p), attitudeGround(p))));
        HudTitle title = layer.add(new HudTitle("orbitbench", "card", HudAnchor.TOP_CENTER));
        title.show("Orbit reached", "Periapsis 182 km  Apoapsis 240 km", 0, 60_000, 500);
        VanillaHud vanilla = new VanillaHud();
        vanilla.guiWidth = W;
        vanilla.guiHeight = H;
        vanilla.statusBars = false;
        vanilla.offhand = -1;
        for (int i = 0; i < 4; i++) {
            now += 400;
            layer.render(new BenchMock.MockDraw(font, W, H), vanilla, 0F);
        }
        now += 400;
        BenchMock.MockDraw d = new BenchMock.MockDraw(font, W, H);
        space(d);
        int hx = (W - 182) / 2;
        int hy = H - 22;
        theme.frame().hotbar(d, p, hx, hy);
        String[] items = {"minecraft:compass", "minecraft:clock", "minecraft:spyglass", "minecraft:map",
                "minecraft:firework_rocket", "minecraft:torch", "minecraft:bread"};
        for (int i = 0; i < items.length; i++) {
            d.item(items[i], hx + 3 + i * 20, hy + 3);
        }
        theme.frame().hotbarSelection(d, p, hx + 2, hy + 2);
        layer.render(d, vanilla, 0F);
        d.save(file);
    }

    /** The attitude ball's sky for this family: the deep accent, darkened, nearly opaque so the horizon reads. */
    static int attitudeSky(Palette p) {
        return 0xD8000000 | Shapes.mix(p.accentDeep() | 0xFF000000, 0xFF000000, 0.3F) & 0xFFFFFF;
    }

    /** Its ground: the caution hue three quarters toward black, a dark umber that does not read as caution. */
    static int attitudeGround(Palette p) {
        return 0xD8000000 | Shapes.mix(p.warn() | 0xFF000000, 0xFF000000, 0.75F) & 0xFFFFFF;
    }

    // --- the navigation console ----------------------------------------------------------------

    static void console(BenchMock.McFont font, Theme theme, int[] series, File file) {
        Console panel = new Console(theme, series);
        BenchMock.MockDraw d = new BenchMock.MockDraw(font, W, H);
        space(d);
        panel.draw(d, -1, -1, 0F);
        d.save(file);
    }

    /** A navigation console as a full-screen panel: a flat map with the orbit's ground track, telemetry, a plan column. */
    static final class Console extends FullScreenPanel {
        private final int[] series;
        private final Box map;
        private final Box status;

        Console(Theme theme, int[] series) {
            super(FullScreen.Mode.FRAMED, theme, WORDS, W, H);
            this.series = series;
            title("Navigation console: Earth");
            hint("{Esc}", "Close");
            hint("{F}", "Follow ship");
            hint("{mouse:left}", "Target");
            hint("{mouse:scroll}", "Zoom");
            Box whole = body();
            Box body = new Box("body", whole.x() + 6, whole.y() + 6, whole.w() - 12, whole.h() - 12);
            int side = Math.max(140, Math.min(184, body.w() * 3 / 10));
            int mapW = body.w() - side - 6;
            int statsY = body.bottom() - StatComponent.HEIGHT;
            int lineY = statsY - 6 - 10;
            this.map = new Box("map", body.x(), body.y(), mapW, lineY - 6 - body.y());
            this.status = new Box("status", body.x(), lineY, mapW, 10);
            Box[] stats = new Box("stats", body.x(), statsY, mapW, StatComponent.HEIGHT).columns(4, 6);
            add(new StatComponent(stats[0].named("altitude"), "Altitude", 182_400).format(v -> v + " m"));
            add(new StatComponent(stats[1].named("speed"), "Speed", 7791).format(v -> v + " m/s"));
            add(new StatComponent(stats[2].named("period"), "Period", 5290).format(OrbitBench::clock));
            add(new StatComponent(stats[3].named("countdown"), "Burn in", 42).format(OrbitBench::clock));
            // The column holds what fits its height with no scrolling: plan, target fields, the hero, the first
            // steps of the sequence. The destructive and disabled keys are on the parts sheet.
            int cx = body.x() + mapW + 6;
            int w = side;
            int y = body.y();
            add(new DescriptionListComponent(new Box("plan", cx, y, w, 3 * DescriptionListComponent.ROW)))
                    .row("Target", "812, -4310").row("Off track", "3.2 km").row("Landing", "00:06:40")
                    .termShare(0.42F);
            y += 3 * DescriptionListComponent.ROW + 4;
            int setW = 30;
            int fieldW = (w - setW - 4) / 2;
            add(new NumberFieldComponent(new Box("x", cx, y, fieldW, ButtonComponent.CONTROL_HEIGHT), -30_000, 30_000, 812,
                    v -> { })).decimals(0);
            add(new NumberFieldComponent(new Box("z", cx + fieldW + 2, y, fieldW, ButtonComponent.CONTROL_HEIGHT), -30_000,
                    30_000, -4310, v -> { })).decimals(0);
            add(new ButtonComponent(new Box("set", cx + w - setW, y, setW, ButtonComponent.CONTROL_HEIGHT), "Set", () -> { }))
                    .role(ButtonComponent.Role.PRIMARY);
            y += ButtonComponent.CONTROL_HEIGHT + 3;
            add(new ButtonComponent(new Box("arm", cx, y, w, ButtonComponent.CONTROL_HEIGHT), "Hold to de-orbit", () -> { }))
                    .role(ButtonComponent.Role.HERO);
            y += ButtonComponent.CONTROL_HEIGHT + 6;
            List<String> steps = List.of("Set a target", "Align the orbit", "Arm the de-orbit", "Drop burn", "Descent");
            int shown = Math.max(1, Math.min(steps.size(), (body.bottom() - y) / 21));
            add(new StepsComponent(new Box("sequence", cx, y, w, shown * 21), steps.subList(0, shown))).vertical(true)
                    .current(Math.min(2, shown - 1));
        }

        @Override
        protected void drawBackground(Draw d, int mx, int my) {
            super.drawBackground(d, mx, my);
            Palette p = this.theme.palette();
            FrameStyle frame = this.theme.frame();
            Box m = this.map;
            frame.well(d, p, m.x(), m.y(), m.w(), m.h(), false);
            int x0 = m.x() + 1;
            int y0 = m.y() + 1;
            int w = m.w() - 2;
            int h = m.h() - 2;
            int grid = p.surfaceEdge();
            for (int i = 1; i < 12; i++) {
                int gx = x0 + i * w / 12;
                d.fill(gx, y0, gx + 1, y0 + h, grid);
            }
            for (int i = 1; i < 6; i++) {
                int gy = y0 + i * h / 6;
                d.fill(x0, gy, x0 + w, gy + 1, i == 3 ? p.frame() : grid);
            }
            int ship = x0 + w * 2 / 5;
            int lastY = Integer.MIN_VALUE;
            for (int x = x0; x < x0 + w; x++) {
                int y = y0 + h / 2 - (int) Math.round(Math.sin((x - x0) * 2 * Math.PI / w + 0.6) * h * 0.34);
                if (x <= ship) {
                    int from = lastY == Integer.MIN_VALUE ? y : lastY;
                    d.fill(x, Math.min(from, y), x + 1, Math.max(from, y) + 1, p.accent());
                } else if ((x - ship) % 3 == 0) {
                    d.fill(x, y, x + 1, y + 1, Shapes.alpha(p.accent(), 0xB0));
                }
                lastY = y;
            }
            int shipY = y0 + h / 2 - (int) Math.round(Math.sin((ship - x0) * 2 * Math.PI / w + 0.6) * h * 0.34);
            d.fill(ship - 2, shipY - 2, ship + 3, shipY + 3, p.frameDark() | 0xFF000000);
            d.fill(ship - 1, shipY - 1, ship + 2, shipY + 2, p.text());
            int target = this.series != null && this.series.length > 1 ? this.series[1] : p.warn();
            int tx = x0 + w * 7 / 10;
            int ty = y0 + h * 3 / 5;
            d.fill(tx - 4, ty, tx - 1, ty + 1, target);
            d.fill(tx + 2, ty, tx + 5, ty + 1, target);
            d.fill(tx, ty - 4, tx + 1, ty - 1, target);
            d.fill(tx, ty + 2, tx + 1, ty + 5, target);
            for (int a = 0; a < 40; a += 2) {
                double t = a * 2 * Math.PI / 40;
                int ex = tx + (int) Math.round(Math.cos(t) * 11);
                int ey = ty + (int) Math.round(Math.sin(t) * 6);
                d.fill(ex, ey, ex + 1, ey + 1, p.warn());
            }
            String caution = "ENTRY STEEP";
            d.textFit("Target locked, 812 m east", this.status.x(), this.status.y() + 1,
                    this.status.w() - d.width(caution) - 8, p.textSoft());
            d.text(caution, this.status.x() + this.status.w() - d.width(caution), this.status.y() + 1, p.warn());
        }
    }

    static String clock(long seconds) {
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    // --- charts in the chroma's own series ------------------------------------------------------------

    /** A line chart of four series and a donut of six slices, both in the theme's series list, over space. */
    static void charts(BenchMock.McFont font, Theme theme, File file) {
        Charts panel = new Charts(theme);
        BenchMock.MockDraw d = new BenchMock.MockDraw(font, W, H);
        space(d);
        panel.draw(d, -1, -1, 0F);
        d.save(file);
    }

    static final class Charts extends PanelComponent {
        Charts(Theme theme) {
            super(theme, WORDS, 8, 8);
            ChartComponent chart = add(new ChartComponent(at(new Box("chart", 8, 20, 250, 190))))
                    .seriesPalette(SeriesPalette.THEME).title("Altitude, km").legend(true).axes(true);
            String[] names = {"Own orbit", "Target", "Second craft", "Reference"};
            for (int s = 0; s < names.length; s++) {
                ChartComponent.Series series = chart.addSeries(names[s]);
                for (int i = 0; i < 24; i++) {
                    series.add(s == 3 ? 180 : 200 + (30 - 8 * s) * Math.sin(i * 0.4 + s));
                }
            }
            add(new DonutChartComponent(at(new Box("donut", 266, 20, 136, 190)))).seriesPalette(SeriesPalette.THEME)
                    .centerLabel("Fuel").slice("Main", 46).slice("Reserve", 18).slice("RCS", 12).slice("Lander", 10)
                    .slice("Margin", 8).slice("Vented", 6);
        }

        @Override
        public int width() {
            return W - 16;
        }

        @Override
        public int height() {
            return H - 16;
        }

        @Override
        protected void drawBackground(Draw d, int mx, int my) {
            Palette p = this.theme.palette();
            this.theme.frame().panel(d, p, this.left, this.top, width(), height());
            this.theme.frame().header(d, p, this.left + 3, this.top + 3, width() - 6, 13);
            d.text("Telemetry", this.left + 8, this.top + 6, p.text());
        }
    }

    // --- every part in every state ------------------------------------------------------------------

    /**
     * Two copies of the same column of parts, the left one over the black sky, the right one over the sunlit
     * planet and cloud: panel with header, section and well; button rest, hover, held, disabled; primary, hero,
     * secondary, destructive; field focused and empty; slots plain, hovered, marked; toggle off and on, checkbox;
     * bars and a stepped groove with its knob; a scroll bar; a popup.
     */
    static void parts(BenchMock.McFont font, Theme theme, File file) {
        BenchMock.MockDraw d = new BenchMock.MockDraw(font, W, H);
        d.fill(0, 0, W / 2, H, 0xFF020306);
        long seed = 3;
        for (int i = 0; i < 60; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x = (int) ((seed >>> 33) % (W / 2));
            int y = (int) ((seed >>> 17) % H);
            d.fill(x, y, x + 1, y + 1, 0xC0F2F4FF);
        }
        d.fill(W / 2, 0, W, H, 0xFF2F68B0);
        d.fill(W / 2, 0, W, 4, 0xFF9CCBFF);
        d.fill(W / 2, 4, W, 8, 0xFFEAF5FF);
        d.fill(W / 2, 60, W, 150, 0xFFEFF4FA);
        d.fill(W / 2 + 30, 180, W, 214, 0xFFE6EEF6);
        column(d, theme, 4);
        column(d, theme, W / 2 + 4);
        d.save(file);
    }

    static void column(Draw d, Theme theme, int x) {
        Palette p = theme.palette();
        FrameStyle f = theme.frame();
        int cw = W / 2 - 8;
        f.panel(d, p, x, 2, cw, 52);
        f.header(d, p, x + 3, 3, cw - 6, 14);
        d.text("Panel", x + 6, 6, p.text());
        f.section(d, p, x + 6, 20, 92, 30);
        d.text("Section", x + 10, 24, p.text());
        d.text("12.40 km", x + 10, 36, p.textSoft());
        f.well(d, p, x + 104, 20, cw - 110, 30, false);
        d.text("Well", x + 108, 24, p.text());
        d.text("T+00:42", x + 108, 36, p.accent());

        int y = 58;
        String[] rest = {"Rest", "Hover", "Held", "Off"};
        int bw = (cw - 6) / 4;
        for (int i = 0; i < 4; i++) {
            int bx = x + i * (bw + 2);
            int face = i == 1 ? p.raisedHover() : i == 3 ? p.disabled() : p.raised();
            f.button(d, p, bx, y, bw, 16, null, face, i == 2 ? Shapes.Relief.PRESSED : Shapes.Relief.RAISED);
            label(d, rest[i], bx, y, bw, i == 3 ? p.disabledText() : p.raisedText());
        }
        y += 20;
        f.button(d, p, x, y, bw, 16, ButtonComponent.Role.PRIMARY, p.primary(), Shapes.Relief.RAISED);
        label(d, "Primary", x, y, bw, p.primaryText());
        f.button(d, p, x + bw + 2, y, bw, 16, ButtonComponent.Role.HERO, p.primary(), Shapes.Relief.RAISED);
        label(d, "Hero", x + bw + 2, y, bw, p.primaryText());
        f.button(d, p, x + 2 * (bw + 2), y, bw, 16, ButtonComponent.Role.SECONDARY, p.raised(), Shapes.Relief.RAISED);
        label(d, "Second", x + 2 * (bw + 2), y, bw, p.text());
        f.button(d, p, x + 3 * (bw + 2), y, bw, 16, ButtonComponent.Role.DESTRUCTIVE, p.destructive(), Shapes.Relief.RAISED);
        label(d, "Abort", x + 3 * (bw + 2), y, bw, p.destructiveText());

        y += 20;
        int fw = (cw - 2) / 2;
        f.field(d, p, x, y, fw, 16, true);
        d.text("-4310", x + 4, y + 4, f.fieldText(p));
        f.field(d, p, x + fw + 2, y, fw, 16, false);
        d.text("x, z", x + fw + 6, y + 4, f.fieldHint(p));

        y += 20;
        f.slot(d, p, x, y, false, false);
        d.item("minecraft:compass", x + 1, y + 1);
        f.slot(d, p, x + 18, y, true, false);
        f.slot(d, p, x + 36, y, false, true);
        d.item("minecraft:spyglass", x + 37, y + 1);
        f.slot(d, p, x + 54, y, false, false);
        int tx = x + 78;
        f.track(d, p, tx, y + 5, 16, 8, p.track());
        f.trackEdge(d, p, tx, y + 5, 16, 8, p.wellEdge());
        f.toggleKnob(d, p, tx, y + 5, p.raised(), true, false);
        f.track(d, p, tx + 20, y + 5, 16, 8, p.accent());
        f.toggleKnob(d, p, tx + 28, y + 5, p.raised(), true, true);
        f.checkbox(d, p, tx + 42, y + 3, 11, false, false, true);
        f.checkbox(d, p, tx + 57, y + 3, 11, true, false, true);
        f.checkbox(d, p, tx + 72, y + 3, 11, true, false, false);

        y += 22;
        f.bar(d, p, x, y, cw / 2 - 2, 7, 0.3F, p.accent());
        f.bar(d, p, x + cw / 2, y, cw / 2, 7, 0.78F, p.warn());
        y += 10;
        f.bar(d, p, x, y, cw / 2 - 2, 7, 0.92F, p.bad());
        f.groove(d, p, x + cw / 2, y + 2, cw / 2 - 8, 3, (cw / 2 - 8) * 2 / 5, 6, true);
        f.knob(d, p, x + cw / 2 + (cw / 2 - 8) * 2 / 5 - 3, y, false);

        y += 14;
        f.popup(d, p, x, y, cw - 10, 44);
        d.text("Periapsis", x + 5, y + 5, p.textSoft());
        d.text("182.4 km", x + cw - 15 - d.width("182.4 km"), y + 5, p.text());
        d.text("Caution", x + 5, y + 17, p.warn());
        d.text("Warning", x + 5, y + 29, p.bad());
        d.text("Nominal", x + 60, y + 17, p.good());
        f.scroller(d, p, x + cw - 6, y, 44, y + 8, 14, false);
    }

    static void label(Draw d, String text, int x, int y, int w, int color) {
        d.text(text, x + (w - d.width(text)) / 2, y + 4, color);
    }
}
