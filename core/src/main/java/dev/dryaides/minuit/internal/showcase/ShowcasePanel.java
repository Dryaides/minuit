package dev.dryaides.minuit.internal.showcase;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.widget.CopyFieldComponent;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.widget.ListComponent;
import dev.dryaides.minuit.theme.Palette;
import dev.dryaides.minuit.widget.PanelComponent;
import dev.dryaides.minuit.widget.ScrollComponent;
import dev.dryaides.minuit.draw.Shapes;
import dev.dryaides.minuit.widget.SideRailComponent;
import dev.dryaides.minuit.draw.TextMeasure;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.internal.MinuitVersion;

import java.util.List;
import java.util.function.Consumer;

public final class ShowcasePanel extends PanelComponent {

    public static final String HOME = "home";

    private static final int RAIL = SideRailComponent.SIZE + SideRailComponent.POP;
    private static final int LIST_MIN = 84;
    private static final int ROW_H = 14;
    private static final int GAP = 6;
    private static final int HEAD = 28;
    private static final int FOOT = 32;

    private final int pw;
    private final int ph;
    private final Showcase.Entry entry;
    private final Showcase.Category category;
    private final Box list;
    private final Box live;
    private final Box info;

    public ShowcasePanel(Words words, Theme theme, int screenWidth, int screenHeight, String place,
                         Consumer<String> open, Runnable back) {
        super(theme, words, left(screenWidth), top(screenHeight));
        this.pw = width(screenWidth);
        this.ph = height(screenHeight);
        this.entry = Showcase.entry(place);
        this.category = this.entry == null ? Showcase.Category.HOME : this.entry.category();
        McScenes.words = words;
        ScreenScenes.tags(ScreenScenes.TAGS.equals(place));
        addBack(this.entry == null ? back : () -> open.accept(HOME));
        addRail(open);
        Box body = at(new Box("body", 8, HEAD, this.pw - 16, this.ph - HEAD - FOOT));
        String url = this.entry == null ? Showcase.SITE : this.entry.url();
        int copyW = Math.min(copyWidth(url), this.pw - 28 - TextMeasure.width(label()));
        this.info = at(new Box("info", 10, this.ph - FOOT + 4, this.pw - 20 - copyW - 8, 22));
        add(new CopyFieldComponent(at(new Box("page", this.pw - 8 - copyW, this.ph - FOOT + 7, copyW, 16)), url));
        if (this.entry == null) {
            this.list = null;
            this.live = body;
            addHome(body, open);
        } else {
            int listW = listWidth(this.pw);
            this.list = new Box("scenes", body.x(), body.y(), listW, body.h());
            this.live = new Box("live", body.x() + listW + GAP, body.y(), body.w() - listW - GAP, body.h());
            addScene(open);
        }
    }

    public static PanelComponent page(Words words, Theme theme, int screenWidth, int screenHeight, String place,
                                      Consumer<String> open, Runnable back) {
        PanelComponent full = ScreenScenes.fullScreen(place, words, theme, screenWidth, screenHeight,
                () -> open.accept(HOME), back);
        if (full != null) {
            ScreenScenes.tags(false);
            return full;
        }
        return new ShowcasePanel(words, theme, screenWidth, screenHeight, place, open, back);
    }

    static int listWidth(int pw) {
        int name = 0;
        for (Showcase.Entry e : Showcase.ENTRIES) {
            name = Math.max(name, TextMeasure.width(e.name()));
        }
        return Math.max(LIST_MIN, Math.min(pw / 2, name + 4 + 4 + ListComponent.BAR + 6));
    }

    private int copyWidth(String url) {
        int button = Math.max(TextMeasure.width(this.words.get("minuit.copy.action")),
                TextMeasure.width(this.words.get("minuit.copy.done"))) - 1 + 12;
        return TextMeasure.width(url) - 1 + 8 + button + 1;
    }

    private String label() {
        return this.entry == null ? "minuit " + MinuitVersion.VERSION : this.entry.className();
    }

    public static int width(int screenWidth) {
        return Math.max(300, Math.min(480, screenWidth - RAIL - 12));
    }

    public static int height(int screenHeight) {
        return Math.max(200, Math.min(320, screenHeight - 12));
    }

    public static int left(int screenWidth) {
        return (screenWidth - width(screenWidth) + RAIL) / 2;
    }

    public static int top(int screenHeight) {
        return (screenHeight - height(screenHeight)) / 2;
    }

    @Override
    public int width() {
        return this.pw;
    }

    @Override
    public int height() {
        return this.ph;
    }

    private void addRail(Consumer<String> open) {
        SideRailComponent rail = add(new SideRailComponent(bounds(), SideRailComponent.Edge.LEFT));
        for (Showcase.Category c : Showcase.Category.values()) {
            String tip = this.words.get(c.nameKey());
            Runnable go = () -> open.accept(c == Showcase.Category.HOME ? HOME : Showcase.of(c).get(0).id());
            if (c.art() != null) {
                rail.action(c.art(), tip, go);
            } else {
                rail.action(c.icon(), tip, go);
            }
        }
        rail.selected(this.category.ordinal(), true);
    }

    private void addHome(Box body, Consumer<String> open) {
        ScrollComponent scroll = add(new ScrollComponent(body));
        scroll.step(20);
        scroll.bottomRoom(4);
        int usable = body.w() - ScrollComponent.BAR - 2;
        int cardW = SiteScenes.HW + 2 * SiteScenes.PAD;
        int cols = Math.max(1, (usable + GAP) / (cardW + GAP));
        int x0 = body.x() + Math.max(0, (usable - cols * cardW - (cols - 1) * GAP) / 2);
        int[] heights = new int[cols];
        for (String[] card : Showcase.HOME) {
            SiteScenes.Stage stage = SiteScenes.home(card[0], this.theme);
            if (stage == null) {
                continue;
            }
            int col = 0;
            for (int i = 1; i < cols; i++) {
                if (heights[i] < heights[col]) {
                    col = i;
                }
            }
            Box box = new Box(card[0], x0 + col * (cardW + GAP), body.y() + 2 + heights[col], Math.min(stage.w, usable),
                    stage.h);
            String target = card[1];
            scroll.add(new StageView(box, stage, target == null ? null : () -> open.accept(target)));
            heights[col] += stage.h + GAP;
        }
    }

    private void addScene(Consumer<String> open) {
        ListComponent<Showcase.Entry> rows = add(new ListComponent<Showcase.Entry>(new Box("scenes", this.list.x() + 2,
                this.list.y() + 3, this.list.w() - 4, this.list.h() - 6), ROW_H, ShowcasePanel::row,
                (Showcase.Entry picked) -> open.accept(picked.id()))).deselectOnEmpty(false);
        rows.setItems(Showcase.of(this.category));
        rows.selected(this.entry);
        SiteScenes.Stage stage = SiteScenes.stage(this.entry.id(), this.theme, false);
        if (stage != null) {
            add(new StageView(new Box("stage", this.live.x() + 4, this.live.y() + 4, this.live.w() - 8,
                    this.live.h() - 8), stage, null));
        }
    }

    private static void row(Draw d, Theme theme, Showcase.Entry e, Box row, boolean hovered, boolean selected) {
        Palette p = theme.palette();
        int ink = selected ? Shapes.textFor(p, p.primaryText(), p.primary()) : hovered ? Shapes.textOn(p, p.raised()) : p.text();
        d.textFit(e.name(), row.x() + 4, row.y() + 3, row.w() - ListComponent.BAR - 6, ink);
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        List<String> tip = super.tooltipAt(mx, my);
        if (tip == null && this.entry != null && this.info.contains(mx, my)) {
            return List.of(this.entry.className(), this.entry.sentence());
        }
        return tip;
    }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
        Palette p = this.theme.palette();
        FrameStyle frame = this.theme.frame();
        frame.panel(d, p, this.left, this.top, this.pw, this.ph);
        Box header = at(new Box("header", 6, 6, this.pw - 12, 18));
        frame.header(d, p, header.x(), header.y(), header.w(), header.h());
        String title = this.words.get("minuit.demo.title");
        int tx = this.left + titleX();
        int ty = this.top + 10;
        d.text(title, tx, ty, p.text());
        d.textFit(this.words.get(this.category.nameKey()), tx + d.width(title) + 8, ty,
                this.pw - 14 - titleX() - d.width(title) - 8, p.textSoft());
        if (this.list != null) {
            frame.section(d, p, this.list.x(), this.list.y(), this.list.w(), this.list.h());
            frame.section(d, p, this.live.x(), this.live.y(), this.live.w(), this.live.h());
        }
        d.textFit(label(), this.info.x(), this.info.y(), this.info.w(), p.text());
        if (this.entry != null) {
            d.textFit(this.entry.sentence(), this.info.x(), this.info.y() + 11, this.info.w(), p.textSoft());
        }
    }
}
