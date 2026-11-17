package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.ImageFamily;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A row of tabs over one page: the shown tab drawn as a chosen option, the others flat until
 * hovered, and a rule under the row. The tabs share the box in equal columns.
 */
public class TabsComponent extends BaseComponent {

    /** The default gap between tabs; a theme changes it through {@link FrameStyle#tabGap}. */
    public static final int GAP = 4;

    private final List<ButtonComponent> tabs = new ArrayList<>();
    private List<Integer> shownOrder;
    private int index;
    /** Milliseconds the page glides in after a switch, eased out. */
    public static final int SLIDE_MS = 170;
    private Glide page = new Glide(Slide.RIGHT, SLIDE_MS);
    /** The gap and box the tab cells were last laid out for; render lays them out again when one changes. */
    /** How the shown tab shows; {@link PressStyle#OVERLAP} by default, {@link PressStyle#SEPARATE} the old ghost tabs. */
    private PressStyle press = PressStyle.OVERLAP;
    /** A bar under the shown tab's label; null follows the family (on for Bedrock, whose tabs carry one). */
    private Boolean underline;
    private boolean separator;
    private String[] badges = new String[0];
    private final List<String> labels = new ArrayList<>();
    private IconArt[] icons = new IconArt[0];
    private int[] tints = new int[0];
    private boolean labelOnShown;
    private int iconSize;
    private int laidGap = GAP, laidX, laidY, laidW, laidH;
    private final IntConsumer onSelect;

    /** @param onSelect the index of the tab clicked, after it is shown */
    public TabsComponent(Box box, List<String> labels, int index, IntConsumer onSelect) {
        super(box);
        this.onSelect = onSelect;
        Box[] cells = box.columns(labels.size(), GAP);
        for (int i = 0; i < labels.size(); i++) {
            int tab = i;
            this.labels.add(labels.get(i));
            this.tabs.add(new ButtonComponent(cells[i], labels.get(i), () -> {
                if (tab != this.index) {
                    this.page = new Glide(tab > this.index ? Slide.RIGHT : Slide.LEFT, SLIDE_MS);
                    this.page.replay();
                }
                select(tab);
                onSelect.accept(tab);
            }).style(ButtonComponent.Style.GHOST));
        }
        select(index);
        this.laidX = this.x;
        this.laidY = this.y;
        this.laidW = this.w;
        this.laidH = this.h;
    }

    /**
     * Lays the tab cells out again when the theme's {@link FrameStyle#tabGap} or this box changed, in
     * place, so the hit boxes clicks test are the cells drawn. Same split as {@link Box#columns}.
     */
    private void layout(int gap) {
        if (gap == this.laidGap && this.x == this.laidX && this.y == this.laidY && this.w == this.laidW
                && this.h == this.laidH) {
            return;
        }
        List<Integer> order = shownTabs();
        int count = order.size();
        int width = (this.w - gap * (count - 1)) / Math.max(1, count);
        int wide = width;
        if (this.labelOnShown && count > 1 && this.index >= 0 && this.index < this.tabs.size()) {
            String label = this.labels.get(this.index);
            int want = iconSpan(this.index, label, this.h) + TextMeasure.width(label) + 10;
            wide = Math.max(width, Math.min(want, this.w - gap * (count - 1) - (count - 1) * this.h));
            width = (this.w - gap * (count - 1) - wide) / (count - 1);
        }
        int at = this.x;
        for (int k = 0; k < count; k++) {
            int i = order.get(k);
            ButtonComponent tab = this.tabs.get(i);
            int cell = this.labelOnShown && count > 1 ? (i == this.index ? wide : width) : width;
            tab.x = at;
            tab.y = this.y;
            tab.w = k == count - 1 ? this.x + this.w - tab.x : cell;
            tab.h = this.h;
            at += cell + gap;
        }
        for (ButtonComponent tab : this.tabs) {
            if (!tab.visible) {
                tab.x = this.x;
                tab.y = this.y;
                tab.w = 0;
                tab.h = this.h;
            }
        }
        this.laidGap = gap;
        this.laidX = this.x;
        this.laidY = this.y;
        this.laidW = this.w;
        this.laidH = this.h;
    }

    /** Sets how the shown tab shows; {@link PressStyle#RAISED_SELECTED} is an option only, never a default. */
    public TabsComponent style(PressStyle press) {
        this.press = press;
        return this;
    }

    public PressStyle style() {
        return this.press;
    }

    /** Draws a bar under the shown tab's label, or not; null, the default, draws it for the Bedrock family only. */
    public TabsComponent underline(Boolean value) {
        this.underline = value;
        return this;
    }

    /** Draws a line under the whole tab row, off by default; a separator component is the usual way to divide a page. */
    public TabsComponent separator(boolean value) {
        this.separator = value;
        return this;
    }

    private static boolean bedrock(FrameStyle style) {
        FrameStyle shape = style instanceof GlassFrame glass ? glass.base() : style;
        return (shape instanceof ImageFamily images ? images.base() : shape) == FrameStyles.BEDROCK;
    }

    public int count() {
        return this.tabs.size();
    }

    public int index() {
        return this.index;
    }

    /**
     * Greys out tab {@code index}: drawn disabled, skipped by clicks and by the keyboard. The
     * {@code tip} lines show over it, to say why; none shows nothing.
     */
    public TabsComponent disabled(int index, boolean disabled, String... tip) {
        ButtonComponent tab = this.tabs.get(index);
        tab.active = !disabled;
        tab.tooltip(tip);
        return this;
    }

    public boolean isDisabled(int index) {
        return !this.tabs.get(index).active;
    }

    /**
     * Takes tab {@code index} out of the strip, or puts it back: the other tabs share the row as if it were not
     * there, and clicks, Tab and Ctrl+Tab skip it. Indexes do not change. When the shown tab is hidden, the
     * nearest shown tab is selected and the select callback runs for it. A bad index is ignored.
     */
    @Incubating
    public TabsComponent hidden(int index, boolean hidden) {
        if (index < 0 || index >= this.tabs.size() || this.tabs.get(index).visible == !hidden) {
            return this;
        }
        this.tabs.get(index).visible = !hidden;
        this.shownOrder = null;
        this.laidW = -1;
        if (hidden && index == this.index) {
            int next = nearestShown(index);
            if (next >= 0) {
                select(next);
                this.onSelect.accept(next);
            }
        }
        return this;
    }

    @Incubating
    public boolean isHidden(int index) {
        return !this.tabs.get(index).visible;
    }

    /** The indexes of the tabs not {@link #hidden}, in order. */
    private List<Integer> shownTabs() {
        if (this.shownOrder == null) {
            List<Integer> shown = new ArrayList<>(this.tabs.size());
            for (int i = 0; i < this.tabs.size(); i++) {
                if (this.tabs.get(i).visible) {
                    shown.add(i);
                }
            }
            this.shownOrder = List.copyOf(shown);
        }
        return this.shownOrder;
    }

    /** The shown tab closest to {@code index}, an enabled one first, the later side on a tie; -1 when all are hidden. */
    private int nearestShown(int index) {
        for (boolean wantActive : new boolean[]{true, false}) {
            for (int dist = 1; dist < this.tabs.size(); dist++) {
                for (int i : new int[]{index + dist, index - dist}) {
                    if (i >= 0 && i < this.tabs.size() && this.tabs.get(i).visible
                            && (!wantActive || this.tabs.get(i).active)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        for (ButtonComponent tab : this.tabs) {
            if (tab.tooltip != null && tab.isOver(mx, my)) {
                return tab.tooltip;
            }
        }
        return super.tooltipAt(mx, my);
    }

    /**
     * The x offset to draw the shown page at, so it glides in from the side of the tab clicked:
     * {@code width} is the page width, the glide 12 % of it. 0 at rest and under {@link #reducedMotion()}.
     */
    public int pageOffset(int width) {
        return Math.round(this.page.offsetX(width * 0.12F));
    }

    /** Shows tab {@code index}; a {@link #hidden} one gives way to the nearest shown tab. */
    public void select(int index) {
        if (index >= 0 && index < this.tabs.size() && !this.tabs.get(index).visible) {
            int next = nearestShown(index);
            index = next >= 0 ? next : index;
        }
        this.index = index;
        for (int i = 0; i < this.tabs.size(); i++) {
            ButtonComponent tab = this.tabs.get(i);
            tab.selected(i == index);
            tab.label = shownLabel(i, i == index);
        }
        this.laidW = -1;
    }

    /**
     * An icon before tab {@code index}'s label, an item ({@link ItemView}) or any {@link IconArt}; null removes it.
     * A bad index is ignored. Drawn in the folder style ({@link PressStyle#SEPARATE}) and the joined styles.
     */
    @Incubating
    public TabsComponent icon(int index, IconArt art) {
        if (index < 0 || index >= this.tabs.size()) {
            return this;
        }
        if (this.icons.length < this.tabs.size()) {
            this.icons = java.util.Arrays.copyOf(this.icons, this.tabs.size());
        }
        this.icons[index] = art;
        this.tabs.get(index).icon = art;
        return this;
    }

    /**
     * The accent tab {@code index} stands for (an era, a category): its face while shown in the joined styles, the
     * bar under it in {@link PressStyle#LINE}, and the accent {@link #accented(Theme)} gives the page; 0 goes back to
     * the theme's. A bad index is ignored.
     */
    @Incubating
    public TabsComponent tint(int index, int color) {
        if (index < 0 || index >= this.tabs.size()) {
            return this;
        }
        if (this.tints.length < this.tabs.size()) {
            this.tints = java.util.Arrays.copyOf(this.tints, this.tabs.size());
        }
        this.tints[index] = color == 0 ? 0 : color | 0xFF000000;
        return this;
    }

    /** The {@link #tint} of the shown tab, or 0 when it has none. */
    @Incubating
    public int selectedTint() {
        return this.index >= 0 && this.index < this.tints.length ? this.tints[this.index] : 0;
    }

    /**
     * {@code base} with the shown tab's {@link #tint} as its accent (and as its mark when the chroma sets one), for the
     * page under the tabs: {@code panel.retheme(tabs.accented(theme))} in the select callback. {@code base} itself when
     * the shown tab has no tint.
     */
    @Incubating
    public Theme accented(Theme base) {
        int c = selectedTint();
        if (c == 0) {
            return base;
        }
        Palette.Builder b = Palette.builder(base.palette()).set(Palette.Role.ACCENT, c)
                .set(Palette.Role.ACCENT_DEEP, Shapes.mix(c, 0xFF000000, 0.25F));
        if (base.palette().mark() != 0) {
            b.set(Palette.Role.MARK, c);
        }
        return new Theme(base.id(), b.build(), base.frame(), base.icons());
    }

    /**
     * True to write a label on the shown tab only, so the others stay icon-only squares of the creative inventory;
     * a tab without an icon keeps its label. The shown tab widens to hold its label. Off by default.
     */
    @Incubating
    public TabsComponent labelOnShown(boolean value) {
        this.labelOnShown = value;
        select(this.index);
        return this;
    }

    private String shownLabel(int i, boolean shown) {
        return this.labelOnShown && !shown && iconOf(i) != null ? "" : this.labels.get(i);
    }

    private IconArt iconOf(int i) {
        return i < this.icons.length ? this.icons[i] : null;
    }

    private int iconSpan(int i, String label, int h) {
        IconArt art = iconOf(i);
        return art == null ? 0 : ItemArt.sideFor(art, room(h - 4)) + (label.isEmpty() ? 0 : 3);
    }

    /** {@code room} capped by {@link #iconSize}, when one is set. */
    private int room(int room) {
        return this.iconSize > 0 ? Math.min(this.iconSize, room) : room;
    }

    /**
     * The icon's cap in GUI px; taller art shrinks to it on whole screen pixels. 0, the default, lets art take the
     * tab face's height less 4. The tabs keep the box's height: give them a box {@code iconSize + 4} tall for 16 px art.
     */
    @Incubating
    public TabsComponent iconSize(int size) {
        this.iconSize = Math.max(0, size);
        this.laidW = -1;
        return this;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        renderTabs(d, theme, mx, my);
        drawKeyCaps(d, theme);
    }

    private void renderTabs(Draw d, Theme theme, int mx, int my) {
        FrameStyle style = theme.frame();
        if (this.press == PressStyle.LINE) {
            layout(0);
            line(d, theme, mx, my);
            return;
        }
        if (this.press != PressStyle.SEPARATE && !SkinStyle.skinsTabs(style)) {
            layout(0);
            joined(d, theme, style, mx, my);
            return;
        }
        int gap = style.tabGap();
        layout(gap);
        if (style.gameWidgets() || SkinStyle.skinsTabs(style)) {
            partTabs(d, theme, style, mx, my, gap);
            return;
        }
        for (int i : shownTabs()) {
            if (gap >= 0 || i != this.index) {
                this.tabs.get(i).draw(d, theme, mx, my, this.delta);
            }
        }
        if (gap < 0 && this.index >= 0 && this.index < this.tabs.size()) {
            this.tabs.get(this.index).draw(d, theme, mx, my, this.delta);
        }
        if (this.separator) {
            d.fill(this.x, this.y + this.h + 2, this.x + this.w, this.y + this.h + 3, theme.palette().surfaceEdge());
        }
    }

    /** Each tab drawn by the frame's tab part, the shown one last when they overlap. */
    private void partTabs(Draw d, Theme theme, FrameStyle style, int mx, int my, int gap) {
        Palette p = theme.palette();
        List<Integer> order = shownTabs();
        int n = order.size();
        int at = order.indexOf(this.index);
        for (int k = 0; k < n; k++) {
            // Overlapping tabs: the shown one is drawn last, over its neighbours' edges.
            int slot = gap >= 0 || at < 0 ? k : k == n - 1 ? at : k >= at ? k + 1 : k;
            int i = order.get(slot);
            ButtonComponent tab = this.tabs.get(i);
            boolean shown = i == this.index;
            boolean lit = tab.active && (tab.focused || tab.isOver(mx, my));
            style.tab(d, p, tab.x, tab.y, tab.w, tab.h, shown, lit);
            int top = tab.y + style.tabInset(tab.h, shown) + (shown ? 2 : 1);
            int bottom = tab.y + tab.h - (shown ? 2 : 3);
            String label = shownLabel(i, shown);
            int icon = iconSpan(i, label, bottom - top);
            int fit = Math.min(d.width(label), tab.w - 6 - icon);
            int left = tab.x + (tab.w - fit - icon) / 2;
            int ink = shown && tab.active ? Shapes.textOn(p, style.selectedFace(p, 0F)) : style.tabText(p, shown, tab.active);
            ItemArt.inRow(d, p, iconOf(i), left, top, bottom - top, room(bottom - top), ink, tab.active);
            d.textIn(label, new Box("", left + icon, top, tab.w - 6 - icon, bottom - top), ink);
            if (slot + 1 < n && gap > 0) {
                int edge = tab.x + tab.w;
                style.tabRule(d, p, edge, tab.y, this.tabs.get(order.get(slot + 1)).x - edge, tab.h);
            }
        }
    }

    /** The tabs as one joined row in {@link #press}, labels on the faces, and the optional bar under the shown one. */
    private void joined(Draw d, Theme theme, FrameStyle style, int mx, int my) {
        Palette p = theme.palette();
        List<Integer> order = shownTabs();
        int n = order.size();
        int[] xs = new int[n + 1];
        int[] faces = new int[n];
        boolean[] shown = new boolean[n];
        for (int k = 0; k < n; k++) {
            int i = order.get(k);
            ButtonComponent tab = this.tabs.get(i);
            xs[k] = tab.x;
            shown[k] = tab.active && i == this.index;
            float hover = tab.active && (tab.focused || tab.isOver(mx, my)) ? 1F : 0F;
            int tint = i < this.tints.length ? this.tints[i] : 0;
            faces[k] = !tab.active ? p.disabled() : shown[k] && tint != 0 ? tint
                    : shown[k] ? style.selectedFace(p, hover)
                    : Shapes.mix(p.raised(), p.raisedHover(), hover);
        }
        xs[n] = this.x + this.w;
        int[] shift = this.press.row(d, p, style, xs, this.y, this.h, faces, shown);
        int faceH = PressStyle.faceHeight(style, this.h);
        boolean bar = this.underline != null ? this.underline : bedrock(style);
        for (int k = 0; k < n; k++) {
            int i = order.get(k);
            ButtonComponent tab = this.tabs.get(i);
            int ink = !tab.active ? p.disabledText() : shown[k] ? Shapes.textOn(p, faces[k]) : p.raisedText();
            String label = shownLabel(i, shown[k]);
            int icon = iconSpan(i, label, faceH);
            int extra = badgeWidth(i);
            int room = tab.w - 6 - extra - icon;
            int fit = d.shrunkWidth(label, room, 0.75F);
            int lx = tab.x + (tab.w - fit - extra - icon) / 2;
            ItemArt.inRow(d, p, iconOf(i), lx, this.y + shift[k], faceH, room(faceH - 4), ink, tab.active);
            lx += icon;
            d.textShrink(label, lx, this.y + shift[k], room, faceH, 0.75F, ink);
            drawBadge(d, theme, i, lx + fit + BADGE_GAP, this.y + shift[k] + (faceH - BadgeComponent.HEIGHT) / 2);
            if (bar && shown[k]) {
                // Bedrock's own tab rule runs under the middle of the label, not its whole width.
                int by = this.y + shift[k] + (faceH + 9) / 2 + 1;
                int u = Math.max(4, fit / 2);
                d.fill(lx + (fit - u) / 2, by, lx + (fit - u) / 2 + u, by + 1, ink);
            } else if (shown[k]) {
                style.selectedMark(d, p, tab.x, this.y + shift[k], tab.w, this.h - shift[k], faces[k]);
            }
        }
        if (this.separator) {
            d.fill(this.x, this.y + this.h + 2, this.x + this.w, this.y + this.h + 3, p.surfaceEdge());
        }
    }

    private static final int BADGE_GAP = 3;
    private static final int LINE_BAR = 2;

    /**
     * A count badge after tab {@code index}'s label ("Online 45"); null or empty removes it. Drawn in the
     * joined and {@link PressStyle#LINE} styles.
     */
    @Incubating
    public TabsComponent badge(int index, String text) {
        if (index < 0 || index >= this.tabs.size()) {
            return this;
        }
        if (this.badges.length < this.tabs.size()) {
            this.badges = java.util.Arrays.copyOf(this.badges, this.tabs.size());
        }
        this.badges[index] = text == null || text.isEmpty() ? null : text;
        return this;
    }

    @Incubating
    public TabsComponent badge(int index, int count) {
        return badge(index, count > 0 ? BadgeComponent.capped(count, 99) : null);
    }

    private String badgeText(int i) {
        return i < this.badges.length ? this.badges[i] : null;
    }

    private int badgeWidth(int i) {
        String text = badgeText(i);
        return text == null ? 0 : BADGE_GAP + TextMeasure.width(text) + 3;
    }

    private void drawBadge(Draw d, Theme theme, int i, int x, int y) {
        String text = badgeText(i);
        if (text == null) {
            return;
        }
        Palette p = theme.palette();
        int w = TextMeasure.width(text) + 3;
        theme.frame().plate(d, p, x, y, w, BadgeComponent.HEIGHT, p.section(), p.surfaceEdge());
        d.text(text, x + 2, y + 2, p.textSoft());
    }

    /** {@link PressStyle#LINE}: flat labels, a rule under the row and a bar in the mark colour under the shown tab. */
    private void line(Draw d, Theme theme, int mx, int my) {
        Palette p = theme.palette();
        d.fill(this.x, this.y + this.h - 1, this.x + this.w, this.y + this.h, p.surfaceEdge());
        for (int i : shownTabs()) {
            ButtonComponent tab = this.tabs.get(i);
            boolean shown = tab.active && i == this.index;
            boolean lit = tab.active && (tab.focused || tab.isOver(mx, my));
            int ink = !tab.active ? p.disabledText() : shown || lit ? p.text() : p.textSoft();
            int extra = badgeWidth(i);
            int room = tab.w - 6 - extra;
            int fit = d.shrunkWidth(tab.label, room, 0.75F);
            int lx = tab.x + (tab.w - fit - extra) / 2;
            int faceH = this.h - LINE_BAR;
            d.textShrink(tab.label, lx, this.y, room, faceH, 0.75F, ink);
            drawBadge(d, theme, i, lx + fit + BADGE_GAP, this.y + (faceH - BadgeComponent.HEIGHT) / 2);
            if (shown) {
                int bar = i < this.tints.length && this.tints[i] != 0 ? this.tints[i] : p.markInk();
                d.fill(tab.x + 2, this.y + this.h - LINE_BAR, tab.x + tab.w - 2, this.y + this.h, bar);
            } else if (lit) {
                d.fill(tab.x + 2, this.y + this.h - 1, tab.x + tab.w - 2, this.y + this.h, p.textFaint());
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.active) {
            return false;
        }
        for (ButtonComponent tab : this.tabs) {
            if (tab.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        return this.active ? this.tabs.stream().filter(tab -> tab.active && tab.visible).map(tab -> (BaseComponent) tab).toList()
                : List.of();
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        this.tabs.forEach(tab -> tab.mouseReleased(mx, my, button));
        return false;
    }

    // --- key caps (RPG kit: category tabs switched by a key) ---------------------------------

    /** The height of a tab's key cap. */
    private static final int CAP_H = 11;
    /** How far a key cap hangs past its tab's bottom right corner, inside the family's bleed. */
    private static final int CAP_OUT = 2;
    private String[] keyCaps = new String[0];
    private String cycleKey;

    /**
     * The key that switches to each tab, in tab order, drawn as a small cap on the tab's bottom right corner: icon
     * tabs of a game inventory ("1", "2", "Q"). Null or empty skips a tab. The keys reach the tabs through
     * {@link #pressKey}, which the host panel calls from its own {@code charTyped} after its widgets, so a text
     * field that is typing keeps the letter: {@code if (!super.charTyped(cp)) tabs.pressKey(cp);}.
     */
    @Incubating
    public TabsComponent keyCaps(String... keys) {
        this.keyCaps = keys == null ? new String[0] : keys.clone();
        return this;
    }

    /** The key that shows the next tab, wrapping, as a "Cycle category" hint names it; null for none. */
    @Incubating
    public TabsComponent cycleKey(String key) {
        this.cycleKey = key;
        return this;
    }

    /**
     * A typed character from the host panel: the tab whose {@link #keyCaps key} it is, or the next tab for the
     * {@link #cycleKey}, is shown and reported to the select callback. Letters match either case. False when no
     * tab took it, the tabs are inactive or hidden, or the tab is disabled.
     */
    @Incubating
    public boolean pressKey(int codepoint) {
        if (!this.active || !this.visible) {
            return false;
        }
        int tab = tabForKey(this.keyCaps, codepoint);
        if (tab < 0 && keyMatches(this.cycleKey, codepoint)) {
            tab = nextTab(shownTabs(), i -> !isDisabled(i), this.index);
        }
        if (tab < 0 || tab >= this.tabs.size() || isDisabled(tab) || isHidden(tab)) {
            return false;
        }
        BaseComponent.click();
        if (tab != this.index) {
            this.page = new Glide(tab > this.index ? Slide.RIGHT : Slide.LEFT, SLIDE_MS);
            this.page.replay();
        }
        select(tab);
        this.onSelect.accept(tab);
        return true;
    }

    /** The first tab whose key is the one {@code codepoint} types, or -1. */
    static int tabForKey(String[] keys, int codepoint) {
        for (int i = 0; i < keys.length; i++) {
            if (keyMatches(keys[i], codepoint)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean keyMatches(String key, int codepoint) {
        if (key == null || key.isEmpty() || key.codePointCount(0, key.length()) != 1) {
            return false;
        }
        int own = key.codePointAt(0);
        return own == codepoint || Character.toLowerCase(own) == Character.toLowerCase(codepoint);
    }

    /** The tab after {@code from} in {@code order} that {@code open} lets through, wrapping; -1 when none does. */
    static int nextTab(List<Integer> order, java.util.function.IntPredicate open, int from) {
        int at = order.indexOf(from);
        for (int k = 1; k <= order.size(); k++) {
            int i = order.get(Math.floorMod(at + k, order.size()));
            if (i != from && open.test(i)) {
                return i;
            }
        }
        return -1;
    }

    private void drawKeyCaps(Draw d, Theme theme) {
        for (int i = 0; i < Math.min(this.keyCaps.length, this.tabs.size()); i++) {
            String key = this.keyCaps[i];
            ButtonComponent tab = this.tabs.get(i);
            if (key == null || key.isEmpty() || !tab.visible || tab.w <= 0) {
                continue;
            }
            List<String> shown = List.of(key);
            int capW = KbdComponent.keysWidth(shown, CAP_H);
            KbdComponent.drawKeys(d, theme, tab.x + tab.w - capW + CAP_OUT, tab.y + tab.h - CAP_H + CAP_OUT, CAP_H,
                    shown, this.active && !isDisabled(i), false);
        }
    }
}
