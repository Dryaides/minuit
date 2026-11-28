import dev.dryaides.minuit.widget.BreadcrumbComponent;
import dev.dryaides.minuit.widget.ButtonComponent;
import dev.dryaides.minuit.widget.DropdownComponent;
import dev.dryaides.minuit.widget.EmptyStateComponent;
import dev.dryaides.minuit.draw.FramedIcon;
import dev.dryaides.minuit.draw.Glyph;
import dev.dryaides.minuit.draw.Icon;
import dev.dryaides.minuit.draw.IconArt;
import dev.dryaides.minuit.widget.MenuComponent;
import dev.dryaides.minuit.widget.SideRailComponent;
import dev.dryaides.minuit.widget.SidebarComponent;
import dev.dryaides.minuit.widget.Span;
import dev.dryaides.minuit.widget.TabsComponent;
import dev.dryaides.minuit.widget.TextFieldComponent;
import dev.dryaides.minuit.widget.Tip;
import dev.dryaides.minuit.widget.TreeComponent;
import dev.dryaides.minuit.internal.TipLayout;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.showcase.SiteScenes.Scene;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.theme.ThemeChoice;
import dev.dryaides.minuit.theme.ThemeFamily;
import dev.dryaides.minuit.theme.Themes;
import dev.dryaides.minuit.internal.ThemeFiles;

import java.io.File;
import java.util.List;

/**
 * Every built-in icon by name: its 9x9 glyph, then its 16x16 drawing ({@link Icon#glyph16()}), in the text ink
 * on the surface colour. A red corner marks the icons that have no 16x16 drawing. Then a slots scene: the same
 * sidebar and buttons with today's 9x9 glyphs (left) and with the 16x16 set (right), plus two tiles; a strips
 * scene (tabs, text field, breadcrumb, menu button, framed icons, side rail) and two open dropdowns, default
 * beside opted in; Tip lines with the half-size icon and with {@code Span.icon(art, 8)}.
 *   java ... IconSheetBench <out folder> [bedrock/bedrock,slate/teal]
 */
public final class IconSheetBench {

    static final int COLS = 6;
    static final int CELL_W = 80;
    static final int CELL_H = 30;
    static final int PAD = 6;

    public static void main(String[] args) throws java.io.IOException {
        Themes.load(ThemeFiles.assemble(ThemeFiles.fromDirectory(WidgetBench.THEMES, "minuit"), p -> { }));
        File out = new File(args[0]);
        out.mkdirs();
        BenchDraw.McFont font = new BenchDraw.McFont();
        String looks = args.length > 1 ? args[1] : "bedrock/bedrock,slate/teal";
        Icon[] icons = Icon.values();
        int rows = (icons.length + COLS - 1) / COLS;
        int w = COLS * CELL_W + 2 * PAD;
        int h = rows * CELL_H + 2 * PAD;
        int shots = 0;
        for (String look : looks.split(",")) {
            String familyId = look.split("/")[0];
            ThemeFamily family = Themes.family(null, familyId);
            ThemeFamily.Chroma chroma = family.chroma(look.split("/")[1]);
            for (ThemeChoice.Variant variant : List.of(ThemeChoice.Variant.LIGHT, ThemeChoice.Variant.DARK)) {
                Palette p = chroma.palette(variant);
                BenchDraw.MockDraw d = new BenchDraw.MockDraw(font, w, h);
                d.fill(0, 0, w, h, p.surface());
                for (int i = 0; i < icons.length; i++) {
                    Icon icon = icons[i];
                    int x = PAD + (i % COLS) * CELL_W;
                    int y = PAD + (i / COLS) * CELL_H;
                    Glyph small = icon.glyph();
                    small.draw(d, x, y + (16 - small.height()) / 2, p.text(), 1F);
                    icon.glyph16().draw(d, x + 20, y, p.text(), 1F);
                    if (!icon.hasGlyph16()) {
                        d.fill(x + 36, y, x + 39, y + 3, 0xFFD03030);
                    }
                    d.text(icon.name(), x, y + 18, p.textSoft());
                }
                String name = familyId + "-" + chroma.id() + "-" + variant.id();
                d.save(new File(out, "icons16-" + name + ".png"));
                shots++;
                Theme theme = new Theme(familyId, p, family.frame());
                shots += WidgetBench.shot(font, slotsScene(theme), -1, -1, out, "icons16-slots-" + name);
                shots += WidgetBench.shot(font, stripsScene(theme), -1, -1, out, "icons16-strips-" + name);
                Theme old = Icon.withGlyphs9(theme);
                shots += WidgetBench.shot(font, slotsScene(old), -1, -1, out, "icons16-slots-old-" + name);
                shots += WidgetBench.shot(font, stripsScene(old), -1, -1, out, "icons16-strips-old-" + name);
                shots += WidgetBench.shot(font, roomsScene(old, "9x9 set (2.x)"), -1, -1, out, "icons16-rooms-old-" + name);
                shots += WidgetBench.shot(font, roomsScene(theme, "16x16 set (3.0 default)"), -1, -1, out, "icons16-rooms-" + name);
                shots += WidgetBench.shot(font, dropdownScene(theme, false), -1, -1, out, "icons16-dropdown9-" + name);
                shots += WidgetBench.shot(font, dropdownScene(theme, true), -1, -1, out, "icons16-dropdown16-" + name);
                BenchDraw.MockDraw tips = new BenchDraw.MockDraw(font, 260, 70);
                tips.fill(0, 0, 260, 70, p.surface());
                tipLines(tips, theme);
                tips.save(new File(out, "icons16-tiplines-" + name + ".png"));
                shots++;
            }
        }
        System.out.println(shots + " icon sheets, " + icons.length + " icons");
        WidgetBench.problems.stream().limit(20).forEach(System.out::println);
    }

    static final Icon[] RAIL = {Icon.SETTINGS, Icon.PALETTE, Icon.EAR, Icon.GLOBE, Icon.USERS, Icon.LOCK};

    static Scene slotsScene(Theme theme) {
        Scene s = new Scene(theme, "Icons 9 / 16");
        SidebarComponent.Item[] small = new SidebarComponent.Item[RAIL.length];
        SidebarComponent.Item[] big = new SidebarComponent.Item[RAIL.length];
        for (int i = 0; i < RAIL.length; i++) {
            String label = RAIL[i].name().charAt(0) + RAIL[i].name().substring(1).toLowerCase();
            small[i] = SidebarComponent.Item.of(label).icon(RAIL[i]);
            big[i] = SidebarComponent.Item.of(label).icon(RAIL[i].glyph16());
        }
        s.put(new SidebarComponent(s.place(12, 26, 130, 112), s).groups(SidebarComponent.Group.of("Default", small)));
        s.put(new SidebarComponent(s.place(150, 26, 130, 112), s).groups(SidebarComponent.Group.of("glyph16", big)));
        s.put(new ButtonComponent(s.place(12, 144, 64, 20), "Leave", () -> { }).icon(Icon.EXIT));
        s.put(new ButtonComponent(s.place(80, 144, 20, 20), "", () -> { }).icon(Icon.SETTINGS));
        s.put(new ButtonComponent(s.place(150, 144, 64, 20), "Leave", () -> { }).icon(Icon.EXIT.glyph16()));
        s.put(new ButtonComponent(s.place(218, 144, 20, 20), "", () -> { }).icon(Icon.SETTINGS.glyph16()));
        s.put(new ButtonComponent(s.place(242, 144, 22, 22), "", () -> { }).icon(IconArt.tile(0x3A8F4A, Icon.CHECK.glyph())));
        s.put(new ButtonComponent(s.place(266, 144, 22, 22), "", () -> { }).icon(IconArt.tile(0xB33A3A, Icon.CLOSE.glyph())));
        return s;
    }

    /** Left column: today's calls. Right column: the same slots opted in to 16 px art. */
    static Scene stripsScene(Theme theme) {
        Scene s = new Scene(theme, "Strips 9 / 16");
        Icon[] tabs = {Icon.EAR, Icon.GLOBE, Icon.USERS};
        List<String> names = List.of("Audio", "Lang", "Team");
        TabsComponent small = s.put(new TabsComponent(s.place(12, 26, 130, 14), names, 0, i -> { }));
        TabsComponent big = s.put(new TabsComponent(s.place(150, 26, 138, 20), names, 0, i -> { })).iconSize(16);
        for (int i = 0; i < tabs.length; i++) {
            small.icon(i, tabs[i].glyph());
            big.icon(i, tabs[i].glyph16());
        }
        s.put(new TextFieldComponent(s.place(12, 52, 130, 18), "", v -> { })).leadingIcon(Icon.SEARCH);
        s.put(new TextFieldComponent(s.place(150, 52, 138, 18), "", v -> { })).leadingIcon(Icon.SEARCH.glyph16())
                .iconSize(16);
        s.put(new BreadcrumbComponent(s.place(12, 76, 130, 14), s, i -> { })).crumbs(List.of(
                BreadcrumbComponent.Crumb.of("Home").icon(Icon.FOLDER), BreadcrumbComponent.Crumb.of("Saves")));
        s.put(new BreadcrumbComponent(s.place(150, 76, 138, 18), s, i -> { })).iconSize(16).crumbs(List.of(
                BreadcrumbComponent.Crumb.of("Home").icon(Icon.FOLDER.glyph16()), BreadcrumbComponent.Crumb.of("Saves")));
        s.put(new MenuComponent(s.place(12, 100, 20, 20), s));
        s.put(new MenuComponent(s.place(150, 100, 20, 20), s)).icon(Icon.SETTINGS.glyph16());
        s.put(new ButtonComponent(s.place(40, 98, 24, 24), "", () -> { }).icon(FramedIcon.of(Icon.SETTINGS)));
        s.put(new ButtonComponent(s.place(178, 98, 26, 26), "", () -> { }).icon(FramedIcon.of(Icon.SETTINGS.glyph16())));
        SideRailComponent rail = s.put(new SideRailComponent(s.place(90, 130, 50, 44), SideRailComponent.Edge.LEFT));
        rail.action(Icon.SETTINGS, "Settings", () -> { }).action(Icon.LOCK, "Lock", () -> { });
        SideRailComponent rail16 = s.put(new SideRailComponent(s.place(238, 130, 50, 44), SideRailComponent.Edge.LEFT));
        rail16.iconSize(16).action(Icon.SETTINGS.glyph16(), "Settings", () -> { }).action(Icon.LOCK.glyph16(), "Lock", () -> { });
        return s;
    }

    /**
     * Every place that draws a kit icon in a room the layout sets, built from the same calls: shot once with the 9x9
     * set and once with the 16x16 default, the two pictures must line up pixel for pixel outside the icons.
     */
    static Scene roomsScene(Theme theme, String title) {
        Scene s = new Scene(theme, title);
        s.put(new SidebarComponent(s.place(12, 26, 130, 90), s).groups(SidebarComponent.Group.of("Rows",
                SidebarComponent.Item.of("Settings").icon(Icon.SETTINGS),
                SidebarComponent.Item.of("Files").icon(Icon.FOLDER).children(SidebarComponent.Item.of("Saves").icon(Icon.DOWNLOAD)),
                SidebarComponent.Item.of("Stone").icon(dev.dryaides.minuit.draw.ItemView.of("minecraft:stone")))));
        s.put(new TreeComponent<>(s.place(150, 26, 138, 50), List.of("Saves", "Logs"), n -> List.of(), n -> n)
                .icon(n -> Icon.FOLDER));
        s.put(new ButtonComponent(s.place(150, 80, 64, 20), "Leave", () -> { }).icon(Icon.EXIT));
        s.put(new ButtonComponent(s.place(218, 80, 20, 20), "", () -> { }).icon(Icon.SETTINGS));
        s.put(new TextFieldComponent(s.place(150, 104, 138, 18), "stone", v -> { })).leadingIcon(Icon.SEARCH);
        s.put(new BreadcrumbComponent(s.place(12, 122, 130, 14), s, i -> { })).crumbs(List.of(
                BreadcrumbComponent.Crumb.of("Home").icon(Icon.FOLDER), BreadcrumbComponent.Crumb.of("Saves")));
        s.put(new EmptyStateComponent(s.place(150, 126, 138, 48), "Nothing yet").icon(Icon.FOLDER));
        SideRailComponent rail = s.put(new SideRailComponent(s.place(90, 140, 50, 44), SideRailComponent.Edge.LEFT));
        rail.action(Icon.SETTINGS, "Settings", () -> { }).action(Icon.LOCK, "Lock", () -> { });
        return s;
    }

    /** An open dropdown, with option icons at 16 px when {@code icons}, without (today's 12 px rows) otherwise. */
    static Scene dropdownScene(Theme theme, boolean icons) {
        Scene s = new Scene(theme, icons ? "Dropdown 16" : "Dropdown");
        DropdownComponent mode = s.put(new DropdownComponent(s.place(12, 28, 130, 20), "Normal", (WidgetBench.W - 300) / 2 + 12,
                200, s::show));
        mode.lines(List.of(new DropdownComponent.Header("Difficulty"),
                entry("Peaceful", DropdownComponent.State.SELECTABLE), entry("Normal", DropdownComponent.State.SELECTED),
                entry("Hard", DropdownComponent.State.DISABLED)));
        if (icons) {
            mode.icon(1, Icon.SUN.glyph16()).icon(2, Icon.SETTINGS.glyph16()).icon(3, Icon.FLAME.glyph16());
        }
        mode.open();
        return s;
    }

    private static DropdownComponent.Entry entry(String name, DropdownComponent.State state) {
        return new DropdownComponent.Entry(name, "", "", "", state, -1F, List.of(), () -> { });
    }

    /** Two Tip cards: the line icon halved (today), and placed on whole screen pixels by {@code Span.icon(art, 8)}. */
    static void tipLines(BenchDraw.MockDraw d, Theme theme) {
        Tip half = Tip.card().title("Today").line(Icon.COIN.glyph16(), Span.of("120 coins", Palette.Role.TEXT)).build();
        Tip placed = Tip.card().title("iconSize 8").line(Span.icon(Icon.COIN.glyph16(), 8), Span.of("120 coins", Palette.Role.TEXT)).build();
        TipLayout.of(d, half, theme).drawParts(d, 6, 6);
        TipLayout.of(d, placed, theme).drawParts(d, 134, 6);
    }
}
