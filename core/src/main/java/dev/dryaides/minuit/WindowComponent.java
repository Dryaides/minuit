package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Maths;

/**
 * A window around a {@link PanelComponent}: drag its title bar to move it, Ctrl+wheel or its corner to
 * scale it, its reset button to put it back. Place and scale are saved in {@link #layouts} under
 * the window's key when a drag ends, never on every frame; the fold is saved with them.
 *
 * <p>Build the content panel at (0, 0): the window moves and scales it. The content receives the
 * mouse in its own coordinates, the wheel unless Ctrl is held, and once the window is clicked the
 * keys, typed text and Tab between its widgets; its tooltips show over the window. Escape gives
 * the keyboard back to the panel holding the window. The content wears the theme the window is
 * drawn in, as long as that theme keeps the content's frame style (a palette change).
 */
public final class WindowComponent extends BaseComponent implements ItemSource, ItemDropTarget {

    /** Set by the client host to the file-backed store; in memory otherwise. */
    public static volatile LayoutStore layouts = LayoutStore.memory();

    private static final int TITLE = 18;
    private static final int TITLE_COMPACT = 13;
    private static final int PAD = 4;
    private static final int GRIP = 6;
    private static final int STRIP_GAP = 2;
    private static final float STEP = 0.05F;

    private final String key;
    private PanelComponent content;
    private TabsComponent strip;
    private BaseComponent trailing;
    private Slide tabSlide;
    private java.util.function.IntFunction<PanelComponent> pageFor;
    private int shownTab;
    private Glide pageGlide;
    private final int homeX;
    private final int homeY;
    private String title = "";
    private boolean movable = true;
    private boolean resizable = true;
    private boolean titled = true;
    private boolean compact;
    private boolean collapsible;
    private boolean collapsed;
    /** The saved fold, worn once the window is made {@link #collapsible}. */
    private boolean savedCollapsed;
    private Runnable onClose;
    private final java.util.List<Box> handles = new java.util.ArrayList<>();
    private int minW;
    private int minH;
    private Box screen;

    private int dx;
    private int dy;
    private float scale = 1F;
    private float defaultScale = 1F;
    /** True once the player has a scale of their own, saved or set this session; only then does it beat defaultScale. */
    private boolean savedScale;
    private int laidW;
    private int laidH;
    private Drag drag = Drag.NONE;
    private double grabX;
    private double grabY;

    private enum Drag { NONE, MOVE, SCALE }

    /**
     * @param key        where the layout is saved, e.g. {@code "mymod:paint"}
     * @param defaultBox the window's place before the player moves it; its size follows the content
     */
    public WindowComponent(String key, PanelComponent content, Box defaultBox) {
        super(defaultBox);
        this.key = key;
        this.content = content;
        this.homeX = defaultBox.x();
        this.homeY = defaultBox.y();
        this.minW = Math.min(content.width(), 40);
        this.minH = Math.min(content.height(), 30);
        LayoutStore.Layout saved = layouts.get(key);
        if (saved != null) {
            this.dx = saved.dx();
            this.dy = saved.dy();
            this.savedScale = Float.isFinite(saved.scale()) && saved.scale() > 0F;
            this.scale = this.savedScale ? saved.scale() : 1F;
            this.savedCollapsed = saved.collapsed();
        }
        place();
    }

    public WindowComponent title(String text) {
        this.title = text;
        return this;
    }

    public WindowComponent movable(boolean on) {
        this.movable = on;
        return this;
    }

    public WindowComponent resizable(boolean on) {
        this.resizable = on;
        place();
        return this;
    }

    /**
     * False hides the title bar, its title and its reset button: the content starts at the top of
     * the frame, so a tab strip can be the window's top. The window then moves from the
     * {@link #dragHandle} areas only.
     */
    public WindowComponent titleBar(boolean shown) {
        this.titled = shown;
        this.collapsed &= shown;
        place();
        return this;
    }

    /**
     * Marks an area of the content, in content coordinates, that moves the window when a press there
     * is not taken by a widget: the empty part of a tab strip, a grip drawn by the caller.
     */
    public WindowComponent dragHandle(Box contentArea) {
        this.handles.add(contentArea);
        return this;
    }

    /** A thinner title bar with a smaller title, for a tool palette. */
    public WindowComponent compact(boolean on) {
        this.compact = on;
        place();
        return this;
    }

    /** Adds a close button to the title bar, which runs {@code action}. */
    public WindowComponent onClose(Runnable action) {
        this.onClose = action;
        return this;
    }

    /** Adds a button that folds the window to its title bar and back; the saved fold comes back with it. */
    public WindowComponent collapsible(boolean on) {
        this.collapsible = on;
        this.collapsed = on && this.savedCollapsed && this.titled;
        place();
        return this;
    }

    public boolean collapsed() {
        return this.collapsed;
    }

    /** Folds or unfolds the window and saves the fold with its place. */
    public void collapse(boolean folded) {
        this.collapsed = folded && this.titled;
        this.savedCollapsed = this.collapsed;
        place();
        save();
    }

    /** Pixels the frame adds around the content across: the padding on both sides. */
    public static int chromeWidth() {
        return 2 * PAD;
    }

    /**
     * Pixels the frame adds around the content down: title band (or top padding with the bar
     * hidden), and bottom padding, so a caller can size the content to a screen.
     */
    public static int chromeHeight(boolean titleBar, boolean compact) {
        return (titleBar ? compact ? TITLE_COMPACT : TITLE : PAD) + PAD;
    }

    /** The smallest the content may be scaled down to, in pixels. */
    public WindowComponent minSize(int width, int height) {
        this.minW = width;
        this.minH = height;
        place();
        return this;
    }

    /** Keeps the whole window inside {@code bounds}, the screen, also after the game window resizes. */
    public WindowComponent within(Box bounds) {
        this.screen = bounds;
        place();
        return this;
    }


    /**
     * The scale the window opens at and {@link #reset} goes back to, and the fixed scale of a window
     * that is not resizable; a scale the player saved still wins on open. 1 by default.
     */
    @Incubating
    public WindowComponent defaultScale(float scale) {
        this.defaultScale = Float.isFinite(scale) && scale > 0 ? scale : 1F;
        if (!this.savedScale) {
            this.scale = this.defaultScale;
        }
        place();
        return this;
    }

    public float scale() {
        return this.scale;
    }

    private float minScale() {
        return Math.max(0.25F, Math.max(this.minW / (float) contentW(), this.minH / (float) contentH()));
    }

    /** The content's size, at least 1, so an empty panel scales like a 1 px one instead of giving NaN. */
    private int contentW() {
        return Math.max(1, this.content.width());
    }

    private int contentH() {
        return Math.max(1, this.content.height());
    }

    private float maxScale() {
        if (this.screen == null) {
            return 3F;
        }
        float byW = (this.screen.w() - 2 * PAD) / (float) contentW();
        float byH = (this.screen.h() - top() - PAD) / (float) contentH();
        return Math.max(minScale(), Math.min(3F, Math.min(byW, byH)));
    }

    /** Applies scale bounds and keeps the window on screen; sets the widget's box. */
    private void place() {
        if (!this.resizable) {
            this.scale = this.defaultScale;
        }
        this.scale = Maths.clamp(this.scale, minScale(), maxScale());
        this.laidW = this.content.width();
        this.laidH = this.content.height();
        this.w = Math.round(this.content.width() * this.scale) + 2 * PAD;
        this.h = this.collapsed ? titleH() : top() + Math.round(this.content.height() * this.scale) + PAD;
        int left = this.homeX + this.dx;
        int top = this.homeY + this.dy;
        if (this.screen != null) {
            left = Maths.clamp(left, this.screen.x(), Math.max(this.screen.x(), this.screen.right() - this.w));
            top = Maths.clamp(top, this.screen.y(), Math.max(this.screen.y(), this.screen.bottom() - this.h));
            this.dx = left - this.homeX;
            this.dy = top - this.homeY;
        }
        this.x = left;
        this.y = top;
        placeStrip();
    }

    private void placeStrip() {
        if (this.strip != null) {
            this.strip.x = this.x + PAD;
            this.strip.y = this.y + titleH() + STRIP_GAP / 2;
            this.strip.w = this.w - 2 * PAD - (this.trailing == null ? 0 : this.trailing.w + 4);
            this.strip.h = ButtonComponent.CONTROL_HEIGHT;
            if (this.trailing != null) {
                this.trailing.x = this.x + this.w - PAD - this.trailing.w;
                this.trailing.y = this.strip.y + (ButtonComponent.CONTROL_HEIGHT - this.trailing.h) / 2;
            }
        }
    }

    private void save() {
        layouts.put(this.key, new LayoutStore.Layout(this.dx, this.dy, this.savedScale ? this.scale : 0F, this.collapsed));
    }

    /** Back to the default place and scale, saved as such. */
    public void reset() {
        this.dx = 0;
        this.dy = 0;
        this.scale = this.defaultScale;
        this.savedScale = false;
        place();
        save();
    }

    private int contentX() {
        return this.x + PAD;
    }

    private int titleH() {
        return this.titled ? this.compact ? TITLE_COMPACT : TITLE : PAD;
    }

    private int top() {
        return titleH() + (this.strip == null ? 0 : ButtonComponent.CONTROL_HEIGHT + STRIP_GAP);
    }

    private int contentY() {
        return this.y + top();
    }

    private double inX(double mx) {
        return (mx - contentX()) / this.scale - pageOffset(true);
    }

    private double inY(double my) {
        return (my - contentY()) / this.scale - pageOffset(false);
    }

    private Box titleBar() {
        return new Box("title", this.x, this.y, this.w, titleH());
    }

    /** The title bar's buttons from the right: close, fold, reset; slot 0 is the rightmost. */
    private Box button(int slot) {
        int size = 11;
        int inset = this.compact ? 1 : PAD;
        return new Box("button", this.x + this.w - PAD - 2 - (slot + 1) * (size + 2), this.y + inset, size, size);
    }

    private int buttons() {
        return (this.onClose != null ? 1 : 0) + (this.collapsible ? 1 : 0) + 1;
    }

    private Box closeBox() {
        return this.onClose == null ? null : button(0);
    }

    private Box foldBox() {
        return this.collapsible ? button(this.onClose != null ? 1 : 0) : null;
    }

    private Box resetBox() {
        return button(buttons() - 1);
    }

    private static boolean over(Box box, double mx, double my) {
        return box != null && box.contains(mx, my);
    }

    private void titleButton(Draw d, Theme theme, Box box, Icon icon, int mx, int my) {
        if (box == null) {
            return;
        }
        Palette p = theme.palette();
        boolean lit = box.contains(mx, my);
        if (lit) {
            Shapes.rounded(d, box.x(), box.y(), box.w(), box.h(), 2, p.raisedHover());
        }
        int color = lit ? p.raisedText() : p.textSoft();
        if (icon == null) {
            int cy = box.y() + box.h() / 2;
            d.fill(box.x() + 2, cy, box.right() - 2, cy + 1, color);
            if (this.collapsed) {
                d.fill(box.x() + box.w() / 2, box.y() + 2, box.x() + box.w() / 2 + 1, box.bottom() - 2, color);
            }
            return;
        }
        IconArt art = theme.icon(icon);
        art.draw(d, box.x() + (box.w() - art.width()) / 2, box.y() + (box.h() - art.height()) / 2, color, 1F);
    }

    private Box grip() {
        return new Box("grip", this.x + this.w - GRIP, this.y + this.h - GRIP, GRIP, GRIP);
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        relayout();
        Palette p = theme.palette();
        theme.frame().shadow(d, p, this.x + 2, this.y + 2, this.w, this.h, p.shadow());
        theme.frame().panel(d, p, this.x, this.y, this.w, this.h);
        if (this.titled) {
            int inset = this.compact ? 2 : PAD;
            theme.frame().header(d, p, this.x + inset, this.y + inset, this.w - 2 * inset, titleH() - inset - 1);
            int room = this.w - 2 * PAD - 6 - buttons() * (this.compact ? 10 : 12);
            if (this.compact) {
                d.push(this.x + inset + 3, this.y + 3, 0.75F);
                d.textFit(this.title, 0, 0, (int) (room / 0.75F), p.text());
                d.pop();
            } else {
                d.textFit(this.title, this.x + PAD + 3, this.y + PAD + 3, room, p.text());
            }
            titleButton(d, theme, closeBox(), Icon.CLOSE, mx, my);
            titleButton(d, theme, foldBox(), null, mx, my);
            titleButton(d, theme, resetBox(), Icon.REFRESH, mx, my);
        }
        if (this.collapsed) {
            return;
        }
        if (this.content.theme() != null && theme != this.content.theme() && theme.frame() == this.content.theme().frame()) {
            this.content.retheme(theme);
        }
        if (this.strip != null) {
            placeStrip();
            this.strip.draw(d, theme, mx, my, 1F);
            if (this.trailing != null) {
                this.trailing.draw(d, theme, mx, my, 1F);
            }
        }
        boolean gliding = pageMoving();
        if (gliding) {
            d.scissor(contentX(), contentY(), contentX() + Math.round(contentW() * this.scale),
                    contentY() + Math.round(contentH() * this.scale));
        }
        d.push(contentX() + pageOffset(true) * this.scale, contentY() + pageOffset(false) * this.scale, this.scale);
        this.content.draw(d, (int) Math.floor(inX(mx)), (int) Math.floor(inY(my)), 1F);
        d.pop();
        if (gliding) {
            d.endScissor();
        }
        if (this.resizable) {
            Box g = grip();
            int color = g.contains(mx, my) || this.drag == Drag.SCALE ? p.raisedHover() : p.frameDark();
            // Drawn inside the frame's border: on the outer corner the dots fall outside a chamfered or rounded frame.
            Insets in = theme.frame().panelInsets();
            int r = g.right() - in.right();
            int b = g.bottom() - in.bottom();
            for (int i = 0; i < GRIP; i += 2) {
                d.fill(r - 1 - i, b - 1, r - i, b, color);
                d.fill(r - 1, b - 1 - i, r, b - i, color);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.visible || !isOver(mx, my)) {
            return false;
        }
        if (this.titled && button == 0) {
            if (over(closeBox(), mx, my)) {
                BaseComponent.click();
                this.onClose.run();
                return true;
            }
            if (over(foldBox(), mx, my)) {
                BaseComponent.click();
                collapse(!this.collapsed);
                return true;
            }
            if (resetBox().contains(mx, my)) {
                BaseComponent.click();
                reset();
                return true;
            }
        }
        if (this.collapsed) {
            if (button == 0 && this.movable && titleBar().contains(mx, my)) {
                grab(mx, my);
            }
            return true;
        }
        if (this.strip != null && this.strip.mouseClicked(mx, my, button)) {
            return true;
        }
        if (this.trailing != null && this.trailing.visible && this.trailing.isOver(mx, my)
                && this.trailing.mouseClicked(mx, my, button)) {
            return true;
        }
        if (button == 0 && this.resizable && grip().contains(mx, my)) {
            this.drag = Drag.SCALE;
            return true;
        }
        if (button == 0 && this.movable && this.titled && titleBar().contains(mx, my)) {
            grab(mx, my);
            return true;
        }
        if (button == 0 && this.movable && !this.titled && this.strip != null && stripRow().contains((int) mx, (int) my)
                && !(this.trailing != null && this.trailing.visible && this.trailing.isOver(mx, my))) {
            grab(mx, my);
            return true;
        }
        if (!this.content.mouseClicked(inX(mx), inY(my), button) && button == 0 && this.movable) {
            for (Box handle : this.handles) {
                if (handle.contains((int) Math.floor(inX(mx)), (int) Math.floor(inY(my)))) {
                    grab(mx, my);
                    break;
                }
            }
        }
        return true;
    }

    /** The window's top band without a title bar: padding, the tab strip's row and its gap; tabs and trailing took their clicks first. */
    private Box stripRow() {
        return new Box("strip", this.x, this.y, this.w, top());
    }

    private void grab(double mx, double my) {
        this.drag = Drag.MOVE;
        this.grabX = mx - this.x;
        this.grabY = my - this.y;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double ddx, double ddy) {
        switch (this.drag) {
            case MOVE -> {
                this.dx = (int) Math.round(mx - this.grabX) - this.homeX;
                this.dy = (int) Math.round(my - this.grabY) - this.homeY;
                place();
                return true;
            }
            case SCALE -> {
                this.scale = (float) Math.max((mx - contentX()) / contentW(),
                        (my - contentY()) / contentH());
                this.savedScale = true;
                place();
                return true;
            }
            default -> {
                return this.content.mouseDragged(inX(mx), inY(my), button, ddx / this.scale, ddy / this.scale);
            }
        }
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (this.drag != Drag.NONE) {
            this.drag = Drag.NONE;
            save();
            return true;
        }
        if (this.strip != null) {
            this.strip.mouseReleased(mx, my, button);
            if (this.trailing != null) {
                this.trailing.mouseReleased(mx, my, button);
            }
        }
        return this.content.mouseReleased(inX(mx), inY(my), button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!isOver(mx, my)) {
            return false;
        }
        if (this.collapsed) {
            return true;
        }
        // Ctrl+wheel scales the window before the content scrolls; the host reports Ctrl in keys.
        if (this.resizable && heldKeys().ctrl() && amount != 0) {
            this.scale += amount > 0 ? STEP : -STEP;
            this.savedScale = true;
            place();
            save();
            return true;
        }
        return this.content.mouseScrolled(inX(mx), inY(my), amount);
    }

    /** A click on the window gives it the keyboard, which it hands to its content. */
    @Override
    protected boolean takesFocus() {
        return true;
    }

    /**
     * Keys go to the content, which moves between its own widgets with Tab and the arrows; a key it
     * leaves goes back to the panel holding the window.
     */
    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        if (this.strip != null && !this.collapsed && key == InputKey.TAB && heldKeys().ctrl() && stepTab(shift ? -1 : 1)) {
            return true;
        }
        return !this.collapsed && this.content.keyPressed(key, shift);
    }

    @Override
    public boolean charTyped(int codepoint) {
        return !this.collapsed && this.content.charTyped(codepoint);
    }

    @Override
    public ItemView itemAt(double mx, double my) {
        if (!isOver(mx, my) || this.collapsed || my < contentY()) {
            return null;
        }
        return ItemSource.under(this.content, inX(mx), inY(my));
    }

    /** The content's drop targets, moved and scaled onto the screen. */
    @Override
    public java.util.List<Drop> dropTargets() {
        if (this.collapsed) {
            return java.util.List.of();
        }
        java.util.List<Drop> out = new java.util.ArrayList<>();
        for (Drop drop : ItemDropTarget.all(this.content)) {
            Box a = drop.area();
            out.add(new Drop(new Box(a.name(), contentX() + Math.round(a.x() * this.scale), contentY() + Math.round(a.y() * this.scale),
                    Math.round(a.w() * this.scale), Math.round(a.h() * this.scale)),
                    drop.hit() == null ? null : (x, y) -> drop.hit().at(Math.round((x - contentX()) / this.scale),
                            Math.round((y - contentY()) / this.scale)),
                    drop.fits(), drop.accept()));
        }
        return out;
    }

    @Override
    public java.util.List<String> tooltipAt(double mx, double my) {
        if (!isOver(mx, my)) {
            return null;
        }
        if (this.strip != null && !this.collapsed) {
            java.util.List<String> tip = this.strip.tooltipAt(mx, my);
            if (tip != null) {
                return tip;
            }
            if (this.trailing != null && this.trailing.visible && this.trailing.isOver(mx, my)) {
                java.util.List<String> own = this.trailing.tooltipAt(mx, my);
                if (own != null) {
                    return own;
                }
            }
        }
        if (!this.collapsed && my >= contentY() && !pageMoving()) {
            java.util.List<String> inner = this.content.tooltipAt(inX(mx), inY(my));
            if (inner != null) {
                return inner;
            }
        }
        return super.tooltipAt(mx, my);
    }

    @Override
    public void tick() {
        this.content.tickAll();
        if (this.trailing != null) {
            this.trailing.tick();
        }
        relayout();
    }

    /**
     * Swaps the content for {@code next}, which glides in from the side {@code from} over 12 % of the content
     * size, eased on the clock and clipped to the content area; null swaps with no motion, and nothing moves
     * under reduced motion. The window keeps its key, place, scale, fold and title. The old page's open
     * overlay is closed and its {@link PanelComponent#closing()} runs once; a page kept and shown again is
     * drawn as it was left. A page of another size re-places the window at once, so pages of one window
     * should share a size. The mouse is mapped through the glide, and tooltips wait until the page has landed.
     */
    @Incubating
    public WindowComponent page(PanelComponent next, Slide from) {
        if (next == null || next == this.content) {
            return this;
        }
        PanelComponent old = this.content;
        old.closeOverlay();
        old.closing();
        this.content = next;
        if (from == null) {
            this.pageGlide = null;
        } else {
            this.pageGlide = new Glide(from, TabsComponent.SLIDE_MS);
            this.pageGlide.replay();
        }
        place();
        return this;
    }

    /**
     * Puts a tab strip on its own row under the title (the title stays) and wires it to {@link #page}: a click
     * on tab {@code i} shows {@code page.apply(i)}, gliding in from the right when {@code i} is further right and
     * from the left otherwise. The function runs on each switch; return a cached panel to keep a page's
     * state. The constructor's content is the page at {@code index}; {@code page} is not called for it. Ctrl+Tab
     * and Ctrl+Shift+Tab move to the next and previous enabled tab. The strip returned takes the usual setters
     * ({@code badge}, {@code style}, {@code icon}, {@code disabled}). With {@link #titleBar} false the strip is
     * the window's top.
     */
    @Incubating
    public TabsComponent tabs(java.util.List<String> labels, int index, java.util.function.IntFunction<PanelComponent> page) {
        this.pageFor = page;
        this.shownTab = index;
        this.strip = new TabsComponent(new Box("tabs", 0, 0, 10, ButtonComponent.CONTROL_HEIGHT), labels, index,
                this::tabChosen);
        place();
        return this.strip;
    }

    /**
     * {@link Slide#NONE} makes a tab switch show its page at once, with no glide; any other value (and the default)
     * keeps the glide from the side of the tab. Call it after {@link #tabs}.
     */
    @Incubating
    public WindowComponent tabSlide(Slide slide) {
        this.tabSlide = slide;
        return this;
    }

    /**
     * A widget at the right end of the tab strip's row, such as a settings button; the tabs take the width that is
     * left. It keeps its own size, is centred on the row, and takes the mouse and the tooltip. Call it after
     * {@link #tabs}; null removes it.
     */
    @Incubating
    public WindowComponent tabTrailing(BaseComponent widget) {
        this.trailing = widget;
        place();
        return this;
    }

    private void tabChosen(int tab) {
        Slide from = this.tabSlide == Slide.NONE ? null : tab > this.shownTab ? Slide.RIGHT : Slide.LEFT;
        this.shownTab = tab;
        page(this.pageFor.apply(tab), from);
    }

    private boolean stepTab(int dir) {
        int count = this.strip.count();
        for (int i = 1; i < count; i++) {
            int tab = Math.floorMod(this.strip.index() + dir * i, count);
            if (!this.strip.isDisabled(tab)) {
                this.strip.select(tab);
                tabChosen(tab);
                return true;
            }
        }
        return false;
    }

    private boolean pageMoving() {
        return this.pageGlide != null && this.pageGlide.moving();
    }

    private float pageOffset(boolean across) {
        if (this.pageGlide == null) {
            return 0F;
        }
        return across ? this.pageGlide.offsetX(contentW() * 0.12F) : this.pageGlide.offsetY(contentH() * 0.12F);
    }

    /** Passes the host's close to the content; the panel holding the window calls it from its own {@code closing()}. */
    @Incubating
    public void closing() {
        this.content.closeOverlay();
        this.content.closing();
    }

    /** Follows a content panel whose size changed since the last {@link #place}, keeping the window on screen. */
    private void relayout() {
        if (this.content.width() != this.laidW || this.content.height() != this.laidH) {
            place();
        }
    }
}
