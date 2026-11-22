package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Inspector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A screen's content without the screen: widgets, the drawing between them, mouse dispatch and
 * tooltips. The game hosts it in {@code client.MinuitScreen}; a bench draws it into an image. Every
 * position is in screen coordinates, the layout's relative boxes moved by {@link #at}.
 */
public abstract class PanelComponent {

    /** Set once by the constructor, except by a panel that lays itself out again for a new screen. */
    protected Theme theme;
    protected final Words words;
    protected int left;
    protected int top;
    protected final List<BaseComponent> widgets = new ArrayList<>();
    /** Removed widgets still showing their disappear, held in {@link #widgets} until it ends; null when none. */
    private List<BaseComponent> leaving;
    /**
     * Drawn over everything through the {@link OverlayLayer} and given the input first, a dropdown's open list for
     * instance. A click outside it only closes it.
     */
    protected BaseComponent overlay;
    /** The popups of every widget drawn inside this panel while it is the root of a frame; see {@link OverlayLayer}. */
    private final OverlayLayer layer = new OverlayLayer();
    private BaseComponent focus;
    /** The stop the keyboard is on, ringed while the player moves with the keys. */
    private BaseComponent cursor;
    /** Where the cursor stood in {@link #stops}, so a stop that vanishes (a greyed end arrow) hands the keys to its neighbour. */
    private int cursorAt = -1;
    private boolean ring;
    private Runnable back;
    private final TipDelay tip = new TipDelay();
    /** Where the last {@link #tipAt} answer came from, for the height its box is laid from. */
    private boolean tipFromLayer;
    private BaseComponent tipOwner;
    /** Set while {@link #tipAt} asks the panel's own {@link #tooltipAt}, the widgets being already asked. */
    private boolean widgetsAsked;
    private List<String> ownLines;
    private Tip ownTip;
    private boolean keyboardNav = true;
    private boolean deselectOnEmpty;
    /** The open dialog {@link #drawBase} left for {@link #drawOverlay}, so a modal lies over everything. */
    private DialogComponent topmost;
    /** The texts cut with "..." in the last frame this panel drew as root, read by {@link #tipAt}. */
    private final CutTips cuts = new CutTips();
    private String cutFull;
    private Tip cutTip;
    private Tip cutOwn;
    private Tip cutMerged;

    protected PanelComponent(Theme theme, Words words, int left, int top) {
        this.theme = theme;
        this.words = words;
        this.left = left;
        this.top = top;
    }

    /**
     * False leaves Tab, Shift+Tab, the arrows, Enter and Space to the screen: the panel no longer moves its
     * keyboard cursor with them or presses the stop it is on (the last button clicked). A focused field, an
     * open popup and Escape still get their keys. On by default.
     */
    /**
     * True lets the player clear selections without a list or grid under the mouse: a click on panel space no widget
     * takes, and an Escape no field or overlay used, clear every {@link Deselectable} on the panel before Escape goes
     * back or closes. Off by default; each component already clears on a click in its own empty space.
     */
    @Incubating
    public PanelComponent deselectOnEmpty(boolean on) {
        this.deselectOnEmpty = on;
        return this;
    }

    /** Clears the selection of every {@link Deselectable} on the panel that allows it; true if one held a selection. */
    @Incubating
    public boolean deselectAll() {
        Set<BaseComponent> seen = new LinkedHashSet<>(this.widgets);
        seen.addAll(stops());
        boolean any = false;
        for (BaseComponent widget : seen) {
            if (widget.visible && widget instanceof Deselectable selectable) {
                any |= selectable.deselect();
            }
        }
        return any;
    }

    @Incubating
    public PanelComponent keyboardNav(boolean on) {
        this.keyboardNav = on;
        if (!on) {
            this.ring = false;
        }
        if (this.cursor != null) {
            this.cursor.cursorOn = on;
        }
        return this;
    }

    /** Puts the keyboard cursor on {@code stop}, null for none, and tells the stops it leaves and reaches. */
    private void setCursor(BaseComponent stop) {
        if (this.cursor != null && this.cursor != stop) {
            this.cursor.cursorOn = false;
        }
        this.cursor = stop;
        if (stop != null) {
            stop.cursorOn = this.keyboardNav;
        }
    }

    /** The back arrow's place in a header, panel coordinates. */
    public static final Box BACK_ARROW = new Box("back", 8, 8, 15, 15);

    private boolean hasBack;

    public abstract int width();

    public abstract int height();

    /** The panel's place on the screen. */
    public Box bounds() {
        return new Box("panel", this.left, this.top, width(), height());
    }

    private Box overlayArea;

    /**
     * The box the open overlay may cover, in the panel's coordinates: the whole screen or canvas the host
     * gives (a demo stage, a site card's canvas), the panel's bounds while none is given.
     */
    public Box overlayArea() {
        return this.overlayArea != null ? this.overlayArea : bounds();
    }

    public void overlayArea(Box area) {
        this.overlayArea = area;
    }

    public Theme theme() {
        return this.theme;
    }

    /** Draws in {@code theme} from the next frame on, layout and state untouched: for a palette change in the same frame style. */
    public void retheme(Theme theme) {
        this.theme = theme;
    }

    /** Where a header's title starts: after the back arrow when the page has one. */
    protected final int titleX() {
        return (this.hasBack ? 28 : 14) + headerOffset();
    }

    /**
     * How far right the back arrow and the title move in the header: room for something the host draws at the
     * header's left end, the theme tab of an edge-to-edge screen. 0 by default.
     */
    protected int headerOffset() {
        return 0;
    }

    /**
     * True for a panel that owns the whole window: the host then draws, back to front, the game, its blur, minuit's
     * own dimming and the {@link ScreenBackground}, as the player set them or as the panel's {@link FullScreen.Look}
     * says, and the game's own dim is left out.
     */
    @Incubating
    public boolean fullScreen() {
        return false;
    }

    private boolean peekOnDrag;

    /**
     * True: while the player drags a slider, a range slider or a colour picker of this panel (or changes one with the
     * keys), everything but that widget's row fades to 15 % so the world behind the screen shows, for a screen whose
     * values change something in the world. Off by default; a widget's own {@code peekOnDrag} wins over this.
     */
    @Incubating
    public PanelComponent peekOnDrag(boolean on) {
        this.peekOnDrag = on;
        return this;
    }

    @Incubating
    public boolean peekOnDrag() {
        return this.peekOnDrag;
    }

    /** How far the drag fade of {@link #peekOnDrag} has gone now, 0 (none) to 1; the host lifts its dim and blur by it. */
    @Internal
    public final float peekShown() {
        return Peek.shown(this);
    }

    /**
     * The back arrow of a sub-page, top left of the header before the title: leaves for the page it
     * was opened from, while the header's cross closes everything. Null adds nothing. A page with
     * a parent calls it once and draws its title at {@link #titleX}.
     */
    protected final void addBack(Runnable back) {
        if (back == null) {
            return;
        }
        this.hasBack = true;
        this.back = back;
        add(new ButtonComponent(at(BACK_ARROW.offset(headerOffset(), 0)), "", back).icon(Icon.BACK).style(ButtonComponent.Style.GHOST)
                .tooltip(this.words.get("minuit.back")));
    }

    protected final Box at(Box relative) {
        return relative.offset(this.left, this.top);
    }

    protected final <W extends BaseComponent> W add(W widget) {
        if (this.words != null) {
            widget.words(this.words);
        }
        if (widget instanceof DialogComponent dialog) {
            dialog.home = this;
        }
        if (this.leaving != null && this.leaving.remove(widget)) {
            this.widgets.remove(widget);
            widget.visible = true;
        }
        this.widgets.add(widget);
        widget.added();
        return widget;
    }

    /**
     * Takes {@code widget} out of the panel: the keyboard and the keyboard cursor leave it when they sit on it or on
     * one of its stops, an overlay it opened closes, and it hears {@link BaseComponent#panelClosed} as it would when
     * the screen closes. The widget can be added again later. One with {@link On#DISAPPEAR} effects is drawn, hidden
     * and taking no input, until they end, and leaves the panel then.
     *
     * @return false when the panel does not hold the widget
     */
    @Incubating
    public boolean remove(BaseComponent widget) {
        if (widget == null || !this.widgets.contains(widget)) {
            return false;
        }
        if (this.leaving != null && this.leaving.contains(widget)) {
            return true;
        }
        if (this.cursor != null && ownerOf(this.cursor) == widget) {
            if (this.cursor != widget) {
                this.cursor.focused = false;
            }
            setCursor(null);
            this.cursorAt = -1;
        }
        if (this.focus == widget) {
            focus(null);
        }
        if (this.overlay == widget) {
            this.overlay = null;
        }
        if (this.topmost == widget) {
            this.topmost = null;
        }
        if (this.tipOwner == widget) {
            this.tipOwner = null;
        }
        if (widget.leavesSlowly()) {
            if (this.leaving == null) {
                this.leaving = new ArrayList<>();
            }
            this.leaving.add(widget);
            return true;
        }
        this.widgets.remove(widget);
        widget.panelClosed();
        return true;
    }

    /** Lets go of the removed widgets whose disappear has ended; each comes back visible if added again. */
    private void dropLeft() {
        if (this.leaving == null) {
            return;
        }
        for (java.util.Iterator<BaseComponent> it = this.leaving.iterator(); it.hasNext(); ) {
            BaseComponent widget = it.next();
            if (!widget.effectLeaving()) {
                it.remove();
                this.widgets.remove(widget);
                widget.visible = true;
                widget.panelClosed();
            }
        }
        if (this.leaving.isEmpty()) {
            this.leaving = null;
        }
    }

    private NoticeComponent notice;

    /**
     * Shows a one-line notice ("Saved", "Name already taken") in this panel's notice line, for the time
     * {@link NoticeComponent#show(AlertComponent.Variant, String)} gives. The line is the first
     * {@link NoticeComponent} the panel added; with none, one is made along the bottom of the panel, 8 pixels in
     * from the sides and 6 from the bottom edge, so a panel gets the standard place without laying it out. That line
     * follows the panel's size each frame and leaves clicks and tips to any widget under it, the bottom buttons.
     */
    @Incubating
    public NoticeComponent notice(AlertComponent.Variant variant, String text) {
        NoticeComponent line = noticeLine();
        line.show(variant, text);
        return line;
    }

    /**
     * As {@link #notice}, only the first time {@code key} is asked, ever: a hint the player reads once, kept by
     * {@link OnceHints}. Returns true when it showed.
     */
    @Incubating
    public boolean noticeOnce(String key, AlertComponent.Variant variant, String text) {
        if (!OnceHints.showOnce(key)) {
            return false;
        }
        notice(variant, text);
        return true;
    }

    /** This panel's notice line, made at the standard place on first use; see {@link #notice}. */
    @Incubating
    public NoticeComponent noticeLine() {
        if (this.notice == null || !this.widgets.contains(this.notice)) {
            for (BaseComponent widget : this.widgets) {
                if (widget instanceof NoticeComponent own) {
                    this.notice = own;
                    this.noticeMade = false;
                    return own;
                }
            }
            this.notice = add(new NoticeComponent(noticeBox()));
            this.noticeMade = true;
        }
        return this.notice;
    }

    /** True while {@link #notice} is the line the panel made, placed from its size each frame. */
    private boolean noticeMade;

    private Box noticeBox() {
        return at(new Box("notice", 8, height() - 6 - NoticeComponent.HEIGHT, Math.max(1, width() - 16), NoticeComponent.HEIGHT));
    }

    /**
     * True for the notice line the panel made, where another widget lies under the point: the line drawn over the
     * bottom buttons leaves them their clicks and tips.
     */
    private boolean yieldsAt(BaseComponent widget, double mx, double my) {
        if (widget != this.notice || !this.noticeMade) {
            return false;
        }
        for (BaseComponent other : this.widgets) {
            if (other != widget && other.visible && other.isOver(mx, my)) {
                return true;
            }
        }
        return false;
    }

    public List<BaseComponent> widgets() {
        dropLeft();
        return List.copyOf(this.widgets);
    }

    /** The boxes a string may be drawn in, screen coordinates. A bench holds every drawn string to them. */
    public List<Box> textBoxes() {
        List<Box> boxes = new ArrayList<>();
        for (BaseComponent widget : this.widgets) {
            if (widget.visible) {
                boxes.add(widget.box());
            }
        }
        if (this.overlay != null) {
            boxes.add(this.overlay.box());
        }
        return boxes;
    }

    public final void draw(Draw d, int mx, int my, float delta) {
        drawBase(d, mx, my, delta);
        drawOverlay(d, mx, my, delta);
    }

    /**
     * Everything but the open overlay: background, widgets, foreground and the focus ring. A container
     * screen draws this, then its items, then {@link #drawOverlay}, so a dropdown lies over the items.
     */
    public final void drawBase(Draw d, int mx, int my, float delta) {
        boolean root = this.layer.begin(d, true);
        if (Inspector.ENABLED && root) {
            Inspector.beginFrame(d);
        }
        if (root) {
            this.cuts.begin(d);
            this.cuts.pointer(mx, my);
            d.cuts = this.cuts;
        }
        dropLeft();
        boolean peek = root && beginPeek(d);
        Peek.seen = false;
        drawBackground(d, mx, my);
        if (this.noticeMade && this.notice != null) {
            Box line = noticeBox();
            this.notice.x = line.x();
            this.notice.y = line.y();
            this.notice.w = line.w();
        }
        this.topmost = null;
        BaseComponent last = this.widgets.isEmpty() ? null : this.widgets.get(this.widgets.size() - 1);
        for (BaseComponent widget : this.widgets) {
            if (widget == last && widget instanceof DialogComponent dialog && dialog.isOpen()) {
                this.topmost = dialog;
                continue;
            }
            if (Inspector.ENABLED && root) {
                Inspector.beginWidget(widget);
            }
            if (root) {
                this.cuts.widget = widget;
            }
            widget.draw(d, this.theme, mx, my, delta);
        }
        if (root) {
            this.cuts.widget = null;
        }
        if (Inspector.ENABLED && root) {
            Inspector.endWidget();
        }
        drawForeground(d, mx, my);
        if (this.ring && !popupOpen() && this.cursor != null && this.cursor.visible) {
            boolean whole = peek && Peek.source() != null && this.cursor.peekRow(Peek.source());
            if (whole) {
                d.pushAlphaAt(Peek.base);
            }
            drawRing(d);
            if (whole) {
                d.popAlpha();
            }
        }
        if (peek) {
            endPeek(d, false);
        }
        if (root) {
            this.layer.end(d);
        }
    }

    /**
     * Opens the drag fade of {@link #peekOnDrag} for this frame's widgets when it is on here; always marks this
     * panel as the one drawing, so a source it no longer draws is forgotten in {@link #endPeek}.
     */
    private boolean beginPeek(Draw d) {
        float level = Peek.shown(this);
        Peek.drawing = this;
        Peek.base = d.alpha();
        Peek.fading = level > 0F;
        if (Peek.fading) {
            d.pushAlpha(Peek.rest(level));
        }
        return true;
    }

    private void endPeek(Draw d, boolean frameEnd) {
        if (Peek.fading) {
            d.popAlpha();
        }
        Peek.end(this, frameEnd);
    }

    /**
     * The popups: this panel's open overlay (a dropdown's list) and every popup its widgets queued in
     * {@link #drawBase}. A panel drawn inside another host only queues its overlay there; the root draws them all.
     */
    public final void drawOverlay(Draw d, int mx, int my, float delta) {
        boolean root = this.layer.begin(d, false);
        boolean peek = root && beginPeek(d);
        BaseComponent open = this.overlay;
        if (open != null) {
            Theme theme = this.theme;
            open.placeOverlay(theme, overlayArea());
            d.overlay(open, mx, my, (on, x, y) -> open.draw(on, theme, x, y, delta)).keys().anchor(open.overlayOpener())
                    .openWhile(() -> this.overlay == open)
                    .onClose(() -> {
                        if (this.overlay == open) {
                            this.overlay = null;
                        }
                    });
        }
        boolean collecting = root && d.cuts == this.cuts;
        if (root) {
            if (Inspector.ENABLED) {
                Inspector.queue(d, this, this.theme, mx, my);
            }
            this.cuts.overlay = collecting;
            this.layer.flush(d, mx, my);
            this.cuts.overlay = false;
        }
        DialogComponent dialog = this.topmost;
        if (dialog != null) {
            this.topmost = null;
            this.cuts.widget = collecting ? dialog : null;
            d.push(0, 0, 1F);
            d.nextLayer();
            dialog.draw(d, this.theme, mx, my, delta);
            d.pop();
            this.cuts.widget = null;
        }
        if (collecting) {
            d.cuts = null;
        }
        if (peek) {
            endPeek(d, true);
        }
    }

    /** True while a popup is open over the panel: its overlay, or a popup a widget drew in the last frame. */
    public boolean popupOpen() {
        return this.overlay != null || this.layer.isOpen();
    }

    OverlayLayer layer() {
        return this.layer;
    }

    private void drawRing(Draw d) {
        BaseComponent owner = ownerOf(this.cursor);
        if (owner == null) {
            return;
        }
        boolean clip = owner != this.cursor;
        if (clip) {
            d.scissor(owner.x, owner.y, owner.x + owner.w, owner.y + owner.h);
        }
        if (this.cursor.drawFocus(d, this.theme)) {
            if (clip) {
                d.endScissor();
            }
            return;
        }
        Box b = this.cursor.focusBox(this.theme.frame());
        Shapes.ring(d, b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, this.cursor.focusCorner(this.theme.frame()) + 2,
                this.theme.palette().text());
        if (clip) {
            d.endScissor();
        }
    }

    /**
     * Every place the keyboard stops on, in reading order: top to bottom, then left to right, a
     * widget that holds others giving its own stops at its place. Hidden and disabled ones are left out.
     */
    public List<BaseComponent> stops() {
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent widget : readingOrder(this.widgets)) {
            if (widget.visible && widget.active && widget.settled()) {
                for (BaseComponent stop : widget.stops()) {
                    if (stop.visible && stop.active && stop.settled()) {
                        stops.add(stop);
                    }
                }
            }
        }
        return stops;
    }

    /** {@code widgets} sorted top to bottom, then left to right. */
    static List<BaseComponent> readingOrder(List<BaseComponent> widgets) {
        List<BaseComponent> sorted = new ArrayList<>(widgets);
        sorted.sort(Comparator.comparingInt((BaseComponent w) -> w.y).thenComparingInt(w -> w.x));
        return sorted;
    }

    /** The stop the keyboard is on, or null. */
    public BaseComponent cursor() {
        return this.cursor;
    }

    private BaseComponent ownerOf(BaseComponent stop) {
        for (BaseComponent widget : this.widgets) {
            if (widget == stop || widget.stops().contains(stop)) {
                return widget;
            }
        }
        return null;
    }

    /** Puts the keyboard on {@code stop}: a field takes the keys, a scroll box brings it into view. */
    private void moveTo(BaseComponent stop, boolean forward) {
        moveTo(stop, forward, null, null);
    }

    /** {@link #moveTo}; an arrow ({@code key}) leaving the stop at {@code from} enters the next one beside it. */
    private void moveTo(BaseComponent stop, boolean forward, InputKey key, Box from) {
        setCursor(stop);
        this.cursorAt = stops().indexOf(stop);
        this.ring = true;
        if (key != null && from != null) {
            stop.enterFrom(key, from);
        } else {
            stop.enter(forward);
        }
        BaseComponent owner = ownerOf(stop);
        if (stop.takesFocus()) {
            focus(owner);
            stop.focused = true;
        } else {
            focus(null);
        }
        reveal(owner);
    }

    private void reveal(BaseComponent owner) {
        if (owner instanceof ScrollComponent scroll && owner != this.cursor) {
            Box b = this.cursor.focusBox();
            scroll.reveal(new Box("stop", b.x(), b.y() + scroll.scroll() - 2, b.w(), b.h() + 4));
        } else if (owner instanceof ListComponent<?> list && owner != this.cursor) {
            list.revealStop(this.cursor);
        } else if (owner instanceof TableComponent<?> table && owner != this.cursor) {
            table.revealStop(this.cursor);
        }
    }

    /** True when {@code stop} lies wholly outside the part of {@code owner} that shows: a scroll box's view, a table's rows. */
    private static boolean hiddenIn(BaseComponent stop, BaseComponent owner) {
        if (owner == null || owner == stop) {
            return false;
        }
        if (owner instanceof ScrollComponent scroll) {
            return !scroll.shows(stop.focusBox());
        }
        if (owner instanceof TableComponent<?> table) {
            return !table.showsStop(stop);
        }
        return false;
    }

    /** False when the point lies on {@code stop} only where {@code owner} cuts it off, outside its view. */
    private static boolean reachableAt(BaseComponent stop, BaseComponent owner, double mx, double my) {
        if (owner == null || owner == stop) {
            return true;
        }
        if (owner instanceof ScrollComponent scroll) {
            return scroll.inView(mx, my);
        }
        if (owner instanceof TableComponent<?> table) {
            return table.inRows(mx, my);
        }
        return true;
    }

    private boolean step(int dir) {
        return step(dir, null);
    }

    private boolean step(int dir, InputKey arrow) {
        List<BaseComponent> stops = stops();
        if (stops.isEmpty()) {
            return false;
        }
        int at = stops.indexOf(this.cursor);
        int next;
        if (at >= 0) {
            next = Math.floorMod(at + dir, stops.size());
        } else if (this.cursorAt >= 0) {
            next = Math.max(0, Math.min(stops.size() - 1, dir > 0 ? this.cursorAt : this.cursorAt - 1));
        } else {
            next = dir > 0 ? 0 : stops.size() - 1;
        }
        moveTo(stops.get(next), dir > 0, arrow, at < 0 ? null : this.cursor.focusBox());
        return true;
    }

    public BaseComponent overlay() {
        return this.overlay;
    }

    /**
     * Closes the open overlay; Escape and a controller's back button (which calls the screen's
     * {@code onClose} directly) both come here before the screen itself closes.
     *
     * @return true when an overlay was open: the key then closes it, not the screen
     */
    public boolean closeOverlay() {
        if (this.layer.closeTop()) {
            return true;
        }
        boolean open = this.overlay != null;
        this.overlay = null;
        return open;
    }

    protected abstract void drawBackground(Draw d, int mx, int my);

    protected void drawForeground(Draw d, int mx, int my) {
    }

    /** Called twenty times a second by the host. */
    public void tick() {
    }

    /** The host's tick: {@link #tick}, then every widget's, windows and sections passing it inside. */
    public final void tickAll() {
        tick();
        for (BaseComponent widget : List.copyOf(this.widgets)) {
            widget.tick();
        }
    }

    /**
     * The tooltip of whatever is under the mouse, or null: the topmost widget's
     * {@link BaseComponent#tooltipAt}. A panel adds tips for its own drawing by overriding this and asking
     * {@code super} first.
     */
    public List<String> tooltipAt(double mx, double my) {
        if (this.widgetsAsked) {
            return null;
        }
        if (this.layer.isOpen()) {
            List<String> lines = this.layer.tooltipAt(mx, my);
            if (lines != null) {
                return lines;
            }
        } else if (this.overlay != null) {
            return this.overlay.tooltipAt(mx, my);
        }
        for (int i = this.widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = this.widgets.get(i);
            List<String> lines = widget.visible && !yieldsAt(widget, mx, my) ? widget.tooltipAt(mx, my) : null;
            if (lines != null) {
                return lines;
            }
        }
        return null;
    }

    /**
     * The tip under the mouse, or null: the open popup's, else the overlay's, else the topmost widget's
     * {@link BaseComponent#tipAt}, else what this panel's own {@link #tooltipAt} adds. A widget's tip wins over the
     * panel's; a panel that shows cards of its own overrides this and asks {@code super} first.
     */
    @Incubating
    public Tip tipAt(double mx, double my) {
        Tip tip = withoutScrolled(walkTip(mx, my));
        int cut = this.cuts.at(mx, my, this.tipFromLayer || this.layer.isOpen() || this.overlay != null);
        return cut < 0 ? tip : withCut(this.cuts.full(cut), tip);
    }

    /**
     * {@code tip} without its plain lines that repeat a text scrolling under the pointer (a row that tips its own cut
     * description), null when nothing else is left: the scroll already shows that text.
     */
    private Tip withoutScrolled(Tip tip) {
        if (tip == null || !this.cuts.anyScrolled() || tip.isEmpty() || !plain(tip)) {
            return tip;
        }
        List<String> kept = new ArrayList<>(tip.parts().size());
        for (Tip.Part part : tip.parts()) {
            String line = ((Tip.Text) part).text();
            if (!this.cuts.repeatsScrolled(line)) {
                kept.add(line);
            }
        }
        if (kept.size() == tip.parts().size()) {
            return tip;
        }
        return kept.isEmpty() ? null : Tip.lines(kept);
    }

    /**
     * The tip over a text cut with "...": its full text alone, or first above the widget's own plain lines unless a
     * line already says it; a disabled widget's reason stays first, the full text under it. A card, an item tip and an empty tip (no tip wanted here) stay as they are, and so does
     * a link's tip.
     */
    private Tip withCut(String full, Tip own) {
        if (own != null && (own.isEmpty() || !plain(own))) {
            return own;
        }
        if (!full.equals(this.cutFull)) {
            this.cutFull = full;
            this.cutTip = Tip.of(full);
            this.cutOwn = null;
        }
        if (own == null) {
            return this.cutTip;
        }
        if (own != this.cutOwn) {
            List<String> lines = new ArrayList<>(own.parts().size() + 1);
            for (Tip.Part part : own.parts()) {
                lines.add(((Tip.Text) part).text());
            }
            if (!lines.contains(full)) {
                boolean reason = this.tipOwner != null && own == this.tipOwner.reasonTip();
                lines.add(reason ? lines.size() : 0, full);
            }
            this.cutOwn = own;
            this.cutMerged = Tip.lines(lines);
        }
        return this.cutMerged;
    }

    private static boolean plain(Tip tip) {
        if (tip.icon() != null || tip.title() != null || tip.badge() != null || !tip.decor().isEmpty()) {
            return false;
        }
        for (Tip.Part part : tip.parts()) {
            if (!(part instanceof Tip.Text text) || text.centred()) {
                return false;
            }
        }
        return true;
    }

    private Tip walkTip(double mx, double my) {
        this.tipFromLayer = false;
        this.tipOwner = null;
        if (this.layer.isOpen()) {
            Tip tip = this.layer.tipAt(mx, my);
            if (tip != null) {
                this.tipFromLayer = true;
                return tip;
            }
        } else if (this.overlay != null) {
            this.tipOwner = this.overlay;
            return this.overlay.tipAt(mx, my);
        }
        for (int i = this.widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = this.widgets.get(i);
            Tip tip = widget.visible && !yieldsAt(widget, mx, my) ? widget.tipAt(mx, my) : null;
            if (tip != null) {
                this.tipOwner = widget;
                return tip;
            }
        }
        List<String> own;
        this.widgetsAsked = true;
        try {
            own = tooltipAt(mx, my);
        } finally {
            this.widgetsAsked = false;
        }
        if (own == null) {
            return null;
        }
        if (own instanceof TipLines carried) {
            return carried.tip();
        }
        if (!own.equals(this.ownLines)) {
            this.ownLines = new java.util.ArrayList<>(own);
            this.ownTip = Tip.lines(this.ownLines);
        }
        return this.ownTip;
    }

    /**
     * The box the tip at ({@code mx}, {@code my}) must stay off, or null: the answer of the topmost widget with a tip
     * there, see {@link BaseComponent#tooltipAvoids}. A widget that hosts a panel passes this on.
     */
    @Incubating
    public Box tooltipAvoids(double mx, double my) {
        return tooltipBox(mx, my, false);
    }

    /** The room the tip at ({@code mx}, {@code my}) may fill beside its row, or null; see {@link BaseComponent#tooltipRoom}. */
    @Incubating
    public Box tooltipRoom(double mx, double my) {
        return tooltipBox(mx, my, true);
    }

    /** {@link #tooltipRoom} when {@code room}, else {@link #tooltipAvoids}. */
    @Incubating
    public Box tooltipBox(double mx, double my, boolean room) {
        if (this.layer.isOpen()) {
            if (this.layer.tipAt(mx, my) != null) {
                return this.layer.tooltipBox(mx, my, room);
            }
        } else if (this.overlay != null) {
            return this.overlay.tooltipBox(mx, my, room);
        }
        for (int i = this.widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = this.widgets.get(i);
            if (widget.visible && !yieldsAt(widget, mx, my) && widget.tipAt(mx, my) != null) {
                return widget.tooltipBox(mx, my, room);
            }
        }
        return null;
    }

    /**
     * Draws the tooltip under the mouse over everything, once the same tip has stayed under it for
     * {@link TipDelay#MS}; the host calls it after {@link #draw}.
     */
    public final void drawTooltip(Draw d, int mx, int my) {
        this.tipFromLayer = false;
        this.tipOwner = null;
        Tip tip = tipAt(mx, my);
        int y = my;
        if (tip != null && this.tipFromLayer) {
            y = this.layer.tooltipY(mx, my);
        } else if (tip != null && this.tipOwner != null) {
            y = this.tipOwner.tooltipY(mx, my);
        }
        d.cutsMuted++;
        try {
            Box avoid = tipBox(tip, mx, my, false);
            Box room = avoid == null ? null : tipBox(tip, mx, my, true);
            this.tip.draw(d, this.theme, tip, mx, y, this.overlayArea, avoid, room);
        } finally {
            d.cutsMuted--;
        }
    }

    private Box tipBox(Tip tip, int mx, int my, boolean room) {
        return tip == null ? null : this.tipFromLayer ? this.layer.tooltipBox(mx, my, room)
                : this.tipOwner != null ? this.tipOwner.tooltipBox(mx, my, room) : null;
    }

    /** The widget holding the keyboard, or null. */
    public BaseComponent focus() {
        return this.focus;
    }

    /**
     * Moves the keyboard cursor to {@code widget}'s first stop, as Tab would, so Enter and Space then press it. A widget
     * with no stop only takes the keyboard.
     */
    public void cursorTo(BaseComponent widget) {
        Objects.requireNonNull(widget, "widget");
        for (BaseComponent stop : stops()) {
            if (stop == widget || widget.stops().contains(stop)) {
                moveTo(stop, true);
                return;
            }
        }
        focus(widget);
    }

    /** Gives the keyboard to {@code widget}, or takes it back for null. */
    public void focus(BaseComponent widget) {
        if (this.focus != null) {
            this.focus.focused = false;
        }
        this.focus = widget;
        if (widget != null) {
            widget.focused = true;
        }
    }

    /**
     * A key from the host. An open overlay takes every key, Escape closing it. Then the field that
     * holds the keyboard, or the stop the keyboard is on, uses the key if it can; an Escape the field
     * leaves takes the keyboard back from it, so in a window the inner field lets go first, then the
     * window. A key left over moves between the {@link #stops}: Tab and Shift+Tab,
     * the arrows; Enter and Space press the stop; Escape goes back when the page has a back arrow.
     *
     * @return false when nothing used the key, so the host may close the screen on Escape
     */
    public boolean keyPressed(InputKey key, boolean shift) {
        if (this.layer.takesKeys()) {
            return this.layer.keyPressed(key, shift);
        }
        if (this.overlay != null && !this.layer.isOpen()) {
            if (key == InputKey.ESCAPE) {
                closeOverlay();
            } else if (!this.overlay.keyPressed(key, shift) && (key == InputKey.ENTER || key == InputKey.SPACE)) {
                this.overlay.activate();
            }
            return true;
        }
        BaseComponent held = this.focus;
        BaseComponent on = this.cursor;
        boolean fromField = held != null && held.visible;
        if (fromField) {
            if (held.keyPressed(key, shift)) {
                return true;
            }
            if (key == InputKey.ESCAPE) {
                if (this.layer.closeTop()) {
                    return true;
                }
                focus(null);
                if (!held.passesKeys()) {
                    return true;
                }
            }
        } else if (this.keyboardNav && on != null && !on.takesFocus() && on.visible && on.active && stops().contains(on)
                && on.keyPressed(key, shift)) {
            this.ring = true;
            reveal(ownerOf(on));
            return true;
        }
        if (!this.keyboardNav && key != InputKey.ESCAPE) {
            return false;
        }
        return switch (key) {
            case TAB -> step(shift ? -1 : 1);
            case UP, LEFT -> step(-1, key);
            case DOWN, RIGHT -> step(1, key);
            case ENTER, SPACE -> {
                if (on == null || !on.visible || !on.active || !stops().contains(on)) {
                    yield false;
                }
                if (on.takesFocus() && held == null) {
                    moveTo(on, true);
                    yield true;
                }
                BaseComponent owner = ownerOf(on);
                if (hiddenIn(on, owner)) {
                    // the player cannot see what the key would press: bring it into view first
                    this.ring = true;
                    reveal(owner);
                    yield true;
                }
                yield on.activate();
            }
            case ESCAPE -> {
                if (this.layer.closeTop()) {
                    yield true;
                }
                // a field's Escape goes straight on to the back, one press (see the field branch above)
                if (!fromField && this.deselectOnEmpty && deselectAll()) {
                    yield true;
                }
                if (this.back == null) {
                    yield false;
                }
                this.back.run();
                yield true;
            }
            default -> false;
        };
    }

    /** True while the focused widget waits for a raw key; the host then sends keys through {@link #rawKey}. */
    public boolean capturing() {
        BaseComponent held = this.focus;
        return held != null && held.visible && held.capturesKeys();
    }

    /** A raw key or mouse button for the capturing widget; true when it used it. */
    public boolean rawKey(KeyPress key) {
        return capturing() && this.focus.keyCaptured(key);
    }

    /** A raw key let go, for the capturing widget; true when it used it. */
    public boolean rawKeyReleased(KeyPress key) {
        return capturing() && this.focus.keyReleasedCaptured(key);
    }

    public boolean charTyped(int codepoint) {
        if (this.layer.takesKeys()) {
            return this.layer.charTyped(codepoint);
        }
        BaseComponent held = this.focus;
        if (held != null && held.visible) {
            return held.charTyped(codepoint);
        }
        BaseComponent on = this.cursor;
        return this.keyboardNav && on != null && !on.takesFocus() && on.visible && on.active && stops().contains(on)
                && on.charTyped(codepoint);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        BaseComponent open = this.overlay;
        if (this.layer.isOpen()) {
            if (this.layer.mouseClicked(mx, my, button)) {
                return true;
            }
        } else if (open != null) {
            if (open.isOver(mx, my)) {
                open.mouseClicked(mx, my, button);
                return true;
            }
            this.overlay = null;
            BaseComponent opener = open.overlayOpener();
            if (opener != null && opener.isOver(mx, my)) {
                return true;
            }
        }
        this.ring = false;
        BaseComponent under = null;
        for (BaseComponent stop : stops()) {
            if (stop.isOver(mx, my) && reachableAt(stop, ownerOf(stop), mx, my)) {
                under = stop;
            }
        }
        setCursor(under);
        BaseComponent clicked = null;
        for (int i = this.widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = this.widgets.get(i);
            if (widget.visible && widget.isOver(mx, my) && !yieldsAt(widget, mx, my)) {
                // the topmost widget under the mouse decides, so a window over a field hides it
                clicked = widget.active && widget.takesFocus() ? widget : null;
                break;
            }
        }
        if (clicked != this.focus) {
            focus(clicked);
        }
        if (capturing() && rawKey(KeyPress.mouse(button))) {
            return true;
        }
        // Topmost first, as drawn; a clicked window comes to the front and keeps the keyboard.
        List<BaseComponent> order = List.copyOf(this.widgets);
        for (int i = order.size() - 1; i >= 0; i--) {
            BaseComponent widget = order.get(i);
            if (widget.visible && !yieldsAt(widget, mx, my) && widget.mouseClicked(mx, my, button)) {
                if (widget instanceof WindowComponent) {
                    this.widgets.remove(widget);
                    this.widgets.add(widget);
                }
                return true;
            }
        }
        return button == 0 && this.deselectOnEmpty && deselectAll();
    }

    public boolean mouseReleased(double mx, double my, int button) {
        this.layer.mouseReleased(mx, my, button);
        boolean any = false;
        for (BaseComponent widget : this.widgets) {
            any |= widget.mouseReleased(mx, my, button);
        }
        return any;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (this.layer.mouseDragged(mx, my, button, dx, dy)) {
            return true;
        }
        for (BaseComponent widget : this.widgets) {
            if (widget.mouseDragged(mx, my, button, dx, dy)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        if (this.layer.isOpen()) {
            if (this.layer.mouseScrolled(mx, my, amount)) {
                return true;
            }
        } else if (this.overlay != null) {
            return true;
        }
        for (int i = this.widgets.size() - 1; i >= 0; i--) {
            BaseComponent widget = this.widgets.get(i);
            if (widget.visible && widget.mouseScrolled(mx, my, amount)) {
                return true;
            }
        }
        return false;
    }

    /** Called by the host when the screen closes. */
    public void closing() {
    }

    /**
     * The host's close: {@link #closing}, then every widget's {@link BaseComponent#panelClosed}, so a widget frees what it
     * holds (a baked texture) whatever the panel's own {@code closing} does.
     */
    @Incubating
    public final void closingAll() {
        closing();
        for (BaseComponent widget : List.copyOf(this.widgets)) {
            widget.panelClosed();
        }
    }

    /** True when Tab ({@code forward}) or Shift+Tab would wrap past the last or first stop, or there is none. */
    boolean cursorAtEnd(boolean forward) {
        if (!this.keyboardNav) {
            return false;
        }
        List<BaseComponent> stops = stops();
        if (stops.isEmpty()) {
            return true;
        }
        int at = stops.indexOf(this.cursor);
        return at >= 0 && at == (forward ? stops.size() - 1 : 0);
    }

    /** Takes the keyboard cursor, its ring and the keyboard off this panel's stops, for a host whose own control takes the keys. */
    void releaseKeys() {
        this.ring = false;
        setCursor(null);
        focus(null);
    }

    /** Puts the keyboard on the first stop ({@code forward}) or the last; false when there is none. */
    boolean enterKeys(boolean forward) {
        List<BaseComponent> stops = stops();
        if (stops.isEmpty()) {
            return false;
        }
        moveTo(stops.get(forward ? 0 : stops.size() - 1), forward);
        return true;
    }
}
