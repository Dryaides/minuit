package dev.dryaides.minuit;

import dev.dryaides.minuit.internal.Redraw;
import dev.dryaides.minuit.internal.HostState;
import dev.dryaides.minuit.internal.Maths;
import java.util.List;
import java.util.function.LongSupplier;

/** Base of the kit's widgets: position, hover state, tooltip. */
public abstract class BaseComponent {

    /** The host's sound cues; the kit itself never names the sound engine. */
    public static UiSound sound() {
        return HostState.sound();
    }

    /** Milliseconds for animations; a bench sets its own to draw a slide frame by frame. */
    public static LongSupplier clock() {
        return HostState.clock();
    }

    /** Skips slides and ticks: a widget jumps to its end state. */
    public static boolean reducedMotion() {
        return HostState.reducedMotion();
    }

    /** The motion style of the screen being built or drawn; see {@link MotionStyle}. */
    public static MotionStyle screenMotion() {
        return HostState.screenMotion();
    }

    /** The player's motion style from {@code config/minuit-client.json}, or null when they chose none. */
    public static MotionStyle playerMotion() {
        return HostState.playerMotion();
    }

    /** Ctrl and Shift as held now, set by the host's input bridge. */
    public static HeldKeys heldKeys() {
        return HostState.keys();
    }

    /** Milliseconds the hover glow takes to come in; it fades out in {@link #HOVER_OUT_MS}. */
    public static final int HOVER_IN_MS = 90;
    public static final int HOVER_OUT_MS = 140;

    public int x;
    public int y;
    public int w;
    public int h;
    public boolean visible = true;
    public boolean active = true;
    public List<String> tooltip;
    TipLines tipCard;
    private List<String> tipLines;
    private Tip tipOfLines;
    private boolean cutTip = true;
    private Tip reasonTip;
    private List<String> reasonLines;
    private Tip invalidTip;
    private List<String> invalidLines;
    private boolean invalidMarked;
    private boolean reasonCaption;
    private Skin skin;
    private Decor[] decors;
    private Theme skinnedFrom;
    private Skin skinnedWith;
    private Theme skinnedTheme;
    /** This widget's motion style over the screen's, or null to follow the screen. */
    public MotionStyle motionStyle;
    /** Holds the keyboard; set by {@link PanelComponent} on a click. */
    public boolean focused;
    /** Set by {@link PanelComponent} while its keyboard cursor stands on this stop; see {@link #keyboardOn}. */
    boolean cursorOn;
    /** 0 at rest, 1 under the mouse, eased between on {@link #clock()}. */
    protected float hoverAnim;
    private long hoverTime;
    /** The frame time of the draw in progress, for a widget that draws others inside it. */
    protected float delta = 1F;
    private Glide glide;
    private float glideDistance;
    private EffectSet effectSet;

    protected BaseComponent(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    protected BaseComponent(Box box) {
        this(box.x(), box.y(), box.w(), box.h());
    }

    /** Shows or hides the widget, running its {@link On#APPEAR} or {@link On#DISAPPEAR} effects on a change. */
    @Incubating
    public BaseComponent visible(boolean visible) {
        boolean was = this.visible;
        this.visible = visible;
        if (this.effectSet != null && was != visible) {
            this.effectSet.start(visible);
        }
        return this;
    }

    /** Incubating. Shows the widget and runs its {@link On#APPEAR} effects again, from wherever they are. */
    @Incubating
    public void appear() {
        this.visible = true;
        if (this.effectSet != null) {
            this.effectSet.start(true);
        }
    }

    /** Incubating. {@code visible(false)}: the widget goes with its {@link On#DISAPPEAR} effects. */
    @Incubating
    public void disappear() {
        visible(false);
    }

    /** A value widget's own peekOnDrag choice; null follows its panel's {@link PanelComponent#peekOnDrag}. */
    Boolean peekChoice;

    /** True when this widget is source or the row holding it, drawn whole while a {@link Peek} fades the rest. */
    boolean peekRow(BaseComponent source) {
        return this == source;
    }

    @Incubating
    public boolean visible() {
        return this.visible;
    }

    @Incubating
    public BaseComponent active(boolean active) {
        this.active = active;
        return this;
    }

    @Incubating
    public boolean active() {
        return this.active;
    }

    /** Sets {@link #motionStyle}; null follows the screen. */
    @Incubating
    public BaseComponent motionStyle(MotionStyle motionStyle) {
        this.motionStyle = motionStyle;
        return this;
    }

    @Incubating
    public MotionStyle motionStyle() {
        return this.motionStyle;
    }

    public Box box() {
        return new Box(getClass().getSimpleName(), this.x, this.y, this.w, this.h);
    }

    /**
     * Slides this widget, and what it draws inside it, with {@code glide} over {@code distance} px:
     * drawn off its place while it moves, not drawn while away. It takes no pointer and no keyboard
     * stop until it rests at its place, so a click never lands on a moving picture. Null removes it.
     */
    public BaseComponent glide(Glide glide, int distance) {
        this.glide = glide;
        this.glideDistance = distance;
        return this;
    }

    public Glide glide() {
        return this.glide;
    }

    /** False while its glide carries it or keeps it away. */
    protected final boolean settled() {
        return (this.glide == null || this.glide.shown() && !this.glide.moving())
                && (this.effectSet == null || !this.effectSet.inTransit());
    }

    /** A panel added this widget: its appear runs. */
    void added() {
        if (this.effectSet != null && this.visible) {
            this.effectSet.start(true);
        }
    }

    /**
     * A panel removes this widget: true when it has a disappear to show first, which this starts. The widget is then
     * hidden; {@link #effectLeaving()} tells when the panel may let it go.
     */
    boolean leavesSlowly() {
        if (this.effectSet == null || !this.visible || !this.effectSet.has(On.DISAPPEAR)) {
            return false;
        }
        visible(false);
        return effectLeaving();
    }

    /** True while a disappear still shows the hidden widget. */
    boolean effectLeaving() {
        return this.effectSet != null && this.effectSet.leavingOn();
    }

    public boolean isOver(double mx, double my) {
        return this.visible && settled() && mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
    }

    public BaseComponent tooltip(String... lines) {
        this.tooltip = lines.length == 0 ? null : List.of(lines);
        this.tipCard = null;
        return this;
    }

    /** A card or item tip in place of plain lines; the last of the two {@code tooltip} calls wins. */
    @Incubating
    public BaseComponent tooltip(Tip tip) {
        this.tipCard = tip == null || tip.isEmpty() ? null : TipLines.of(tip);
        this.tooltip = null;
        return this;
    }

    /** The game draws a tip's box from this far above the point it is given. */
    static final int TIP_RISE = 16;

    /**
     * The height the host lays this widget's tip from, in place of the pointer's: a widget whose tip would hide the
     * things it names returns a height that puts the tip's box under itself.
     */
    public int tooltipY(double mx, double my) {
        return (int) Math.floor(my);
    }

    /**
     * The box this widget's tip must not cover while the mouse is at ({@code mx}, {@code my}), or null: the host
     * then lays the tip under the box, above it when there is no room under. A row whose tip explains the row
     * returns its own box, so the tip hides neither the row nor the one the player reads next.
     */
    @Incubating
    public Box tooltipAvoids(double mx, double my) {
        return null;
    }

    /**
     * Free room beside {@link #tooltipAvoids} the tip may fill when it can sit neither under nor above that box, in the same
     * coordinates, or null: the tip then goes under the box. A row with an empty cell next to it on its line
     * returns that cell, so the tip covers no row the player reads next.
     */
    @Incubating
    public Box tooltipRoom(double mx, double my) {
        return null;
    }

    /** {@link #tooltipRoom} when {@code room}, else {@link #tooltipAvoids}: the one call a container passes on. */
    @Incubating
    public final Box tooltipBox(double mx, double my, boolean room) {
        return room ? tooltipRoom(mx, my) : tooltipAvoids(mx, my);
    }

    /**
     * The lines to show while the mouse is at ({@code mx}, {@code my}), or null. {@link PanelComponent} asks
     * every widget and draws the answer; a widget that holds others, or whose tip depends on the part
     * under the mouse, overrides this.
     */
    public List<String> tooltipAt(double mx, double my) {
        List<String> state = stateLines();
        if (state != null) {
            return isOver(mx, my) ? state : null;
        }
        if (this.tipCard != null) {
            return isOver(mx, my) ? this.tipCard : null;
        }
        return this.tooltip != null && isOver(mx, my) ? this.tooltip : null;
    }

    /**
     * The tip to show while the mouse is at ({@code mx}, {@code my}), or null. The default reads
     * {@link #tooltipAt}: the {@link #tooltip(Tip)} card or an item's tooltip as they are, other lines as a
     * {@link Tip#lines}. An empty tip hides the tips beneath, as an empty list does. A widget that shows cards
     * overrides this.
     */
    @Incubating
    public Tip tipAt(double mx, double my) {
        Tip state = stateTip();
        if (state != null) {
            return isOver(mx, my) ? state : null;
        }
        List<String> lines = tooltipAt(mx, my);
        if (lines == null) {
            return null;
        }
        if (lines instanceof TipLines carried) {
            return carried.tip();
        }
        if (lines.isEmpty()) {
            return Tip.lines(List.of());
        }
        if (!lines.equals(this.tipLines)) {
            this.tipLines = new java.util.ArrayList<>(lines);
            this.tipOfLines = Tip.lines(this.tipLines);
        }
        return this.tipOfLines;
    }

    /**
     * False: a text this component or its children cut with "..." neither scrolls under the pointer nor shows its
     * full text as a tip, for a marquee or a teaser cut on purpose. On by default: a hovered cut text scrolls to show
     * all of it, and shows it as a tip instead when motion is off.
     */
    @Incubating
    public BaseComponent cutTip(boolean on) {
        this.cutTip = on;
        return this;
    }

    /**
     * Greys this widget out, as {@code active = false} does, and shows {@code reason} as its tip while it stays
     * disabled, in place of its usual tip; no reason keeps the usual tip. {@code disabled(false)} gives the widget
     * back and drops the reason. The same words as the {@code disabled(index, on, tip)} of the widgets with parts.
     */
    @Incubating
    public BaseComponent disabled(boolean on, String... reason) {
        this.active = !on;
        this.reasonLines = on && reason.length > 0 ? List.of(reason) : null;
        this.reasonTip = this.reasonLines == null ? null : Tip.lines(this.reasonLines);
        return this;
    }

    /**
     * True: while this widget is disabled with a reason, the reason's first line is also drawn under the widget, in
     * the faint text colour and cut to its width, for a player who never hovers. The line sits 2 pixels below the
     * box and takes 9; leave that room in the layout. The tip still shows the whole reason. Off by default.
     */
    @Incubating
    public BaseComponent reasonCaption(boolean on) {
        this.reasonCaption = on;
        return this;
    }

    /** The height {@link #reasonCaption} draws under the box: a 2 pixel gap and a text line. Incubating. */
    public static final int REASON_CAPTION_HEIGHT = 11;

    /** The disabled reason while it shows, else null; the panel lays a cut text's full tip under it, not over it. */
    final Tip reasonTip() {
        return this.active ? null : this.reasonTip;
    }

    /** Text entries: the invalid look and {@code message} as the tip, until a call with no message. */
    final void markInvalid(String... message) {
        this.invalidLines = message.length == 0 ? null : List.of(message);
        this.invalidTip = this.invalidLines == null ? null : Tip.lines(this.invalidLines);
        this.invalidMarked = this.invalidLines != null;
    }

    /** The invalid look without a tip, for an older {@code invalid(boolean)}. */
    final void markInvalid(boolean on) {
        markInvalid();
        this.invalidMarked = on;
    }

    /** The red ring of {@link #markInvalid}; a widget made of several boxes rings each one. */
    void drawInvalid(Draw d, Theme t) {
        FormLook.invalidRing(d, t, this.x, this.y, this.w, this.h);
    }

    final boolean markedInvalid() {
        return this.invalidMarked;
    }

    private Tip stateTip() {
        Tip reason = reasonTip();
        return reason != null ? reason : this.invalidTip;
    }

    private List<String> stateLines() {
        return !this.active && this.reasonTip != null ? this.reasonLines : this.invalidLines;
    }

    /** Draws the widget; {@code delta} is the frame time in ticks, for animations. */
    public final void draw(Draw d, Theme theme, int mx, int my, float delta) {
        EffectSet fx = this.effectSet;
        if (fx != null && fx.transitOn()) {
            fx.stepTransit(motion() == MotionStyle.NONE);
        }
        if (!this.visible && (fx == null || !fx.leaving) || this.glide != null && this.glide.away()) {
            return;
        }
        boolean widened = d.clipsChildrenOf(d.cutComponent) && widenClip(d, mx, my);
        float gx = this.glide == null ? 0F : this.glide.offsetX(this.glideDistance);
        float gy = this.glide == null ? 0F : this.glide.offsetY(this.glideDistance);
        boolean lifted = Peek.lifts(this);
        if (lifted) {
            d.pushAlphaAt(Peek.base);
        }
        boolean faded = fx != null && fx.alpha < 1F;
        if (fx != null) {
            gx += fx.dx;
            gy += fx.dy;
        }
        if (faded) {
            d.pushAlpha(fx.alpha);
        }
        boolean moved = gx != 0F || gy != 0F;
        if (moved) {
            d.push(gx, gy, 1F);
        }
        this.delta = delta;
        boolean hovered = this.active && isOver(mx, my);
        this.hoverAnim = hoverStep(this.hoverAnim, hovered, Redraw.quietClock());
        if (this.hoverAnim != (hovered ? 1F : 0F)) {
            Redraw.ask();
        }
        Skin cascaded = d.cascadeSkin;
        Skin worn = this.skin != null ? this.skin : cascaded;
        Theme given = SkinStyle.unskinned(theme);
        Theme shown = worn == null ? given : skinned(given, worn);
        float hoverWas = d.partHover;
        boolean activeWas = d.partActive;
        boolean cutsOffWas = d.cutsOff;
        BaseComponent cutterWas = d.cutComponent;
        boolean cutHoveredWas = d.cutHovered;
        d.cutsOff = cutsOffWas || !this.cutTip;
        d.cutComponent = this;
        d.cutHovered = hovered;
        d.partHover = this.hoverAnim;
        d.partActive = this.active;
        d.cascadeSkin = this.skin != null ? this.skin.inherited() : cascaded;
        Theme outer = d.useTheme(shown);
        if (this.decors != null) {
            decorate(d, false);
        }
        int faceX = 0;
        int faceY = 0;
        if (fx != null) {
            MotionStyle style = motion();
            long now = Redraw.quietClock();
            fx.step(shown.frame(), effectStates(hovered), style == MotionStyle.NONE, style == MotionStyle.BOUNCY, now);
            fx.stepFired(shown.frame(), style == MotionStyle.NONE, now);
            faceX = fx.shakeDx;
            faceY = -fx.lift;
            if (fx.lift > 0) {
                d.nextLayer(); // the shadow may fall on a neighbour's words
                shown.frame().dropShadow(d, shown.palette(), this.x, this.y, this.w, this.h, fx.lift);
            }
            if (faceX != 0 || faceY != 0) {
                d.push(faceX, faceY, 1F);
            }
        }
        render(d, shown, mx - Math.round(gx) - faceX, my - Math.round(gy) - faceY, hovered);
        if (fx != null) {
            if (fx.tint > 0F && !drawsTintItself()) {
                drawTint(d, shown, this.x, this.y, this.w, this.h);
            }
            if (fx.outline != null || fx.glow != null || fx.pulse != null) {
                int g = fx.grow;
                d.nextLayer(); // a ring past the box may fall on a neighbour's words
                EffectSet.drawRings(d, shown, fx, this.x - g, this.y - g, this.w + 2 * g, this.h + 2 * g);
            }
        }
        if (this.invalidMarked) {
            drawInvalid(d, shown);
        }
        if (faceX != 0 || faceY != 0) {
            d.pop();
        }
        if (this.reasonCaption && !this.active && this.reasonLines != null) {
            d.textFit(this.reasonLines.get(0), this.x, this.y + this.h + 2, this.w, shown.palette().textFaint());
        }
        if (this.decors != null) {
            decorate(d, true);
        }
        d.useTheme(outer);
        d.cascadeSkin = cascaded;
        d.partHover = hoverWas;
        d.partActive = activeWas;
        d.cutsOff = cutsOffWas;
        d.cutComponent = cutterWas;
        d.cutHovered = cutHoveredWas;
        if (moved) {
            d.pop();
        }
        if (faded) {
            d.popAlpha();
        }
        if (lifted) {
            d.popAlpha();
        }
        if (widened) {
            d.endScissor();
            d.scissor(d.childClip(0), d.childClip(1), d.childClip(2), d.childClip(3));
        }
    }

    private Theme skinned(Theme theme, Skin worn) {
        if (theme != this.skinnedFrom || worn != this.skinnedWith) {
            this.skinnedFrom = theme;
            this.skinnedWith = worn;
            this.skinnedTheme = new Theme(theme.id(), theme.palette(), new SkinStyle(theme.frame(), worn, theme), theme.icons());
        }
        return this.skinnedTheme;
    }

    private void decorate(Draw d, boolean over) {
        for (Decor decor : this.decors) {
            if (decor.isOver() == over) {
                decor.draw(d, this.x, this.y, this.w, this.h);
            }
        }
    }

    /**
     * Incubating. Pictures in place of the frame parts this widget draws: its button plate, its panel, its slots.
     * A panel hands the skin's named parts to its children, unless a child sets its own. Null removes it.
     */
    @Incubating
    public BaseComponent skin(Skin skin) {
        this.skin = skin;
        return this;
    }

    /** Incubating. {@code skin(Skin.of(picture))}: one picture for the part this widget draws. */
    @Incubating
    public BaseComponent skin(Picture picture) {
        return skin(picture == null ? null : Skin.of(picture));
    }

    /** Incubating. A picture drawn under the widget, filling its box: {@code decor(Decor.under(picture))}. */
    @Incubating
    public BaseComponent background(Picture picture) {
        return decor(Decor.under(picture));
    }

    /** Incubating. A picture drawn over the widget, filling its box: {@code decor(Decor.over(picture))}. */
    @Incubating
    public BaseComponent overlay(Picture picture) {
        return decor(Decor.over(picture));
    }

    /** Incubating. Replaces the widget's decorations; none clears them. */
    @Incubating
    public BaseComponent decor(Decor... decors) {
        this.decors = decors == null || decors.length == 0 ? null : decors.clone();
        return this;
    }

    /** The hover glow after the time since the last frame; a jump under {@link #reducedMotion()}. */
    float hoverStep(float from, boolean hovered, long now) {
        long last = this.hoverTime;
        this.hoverTime = now;
        return glow(from, hovered, last == 0 ? -1 : now - last);
    }

    /**
     * A hover glow {@code dtMs} after it was {@code from}: in over {@link #HOVER_IN_MS}, out over
     * {@link #HOVER_OUT_MS}. It jumps under {@link #reducedMotion()} and on a first frame ({@code dtMs < 0}).
     */
    static float glow(float from, boolean hovered, long dtMs) {
        if (reducedMotion() || dtMs < 0) {
            return hovered ? 1F : 0F;
        }
        float dt = Maths.clamp(dtMs, 0L, 250L);
        return hovered ? Math.min(1F, from + dt / HOVER_IN_MS) : Math.max(0F, from - dt / HOVER_OUT_MS);
    }

    private int effectStates(boolean hovered) {
        int held = 0;
        if (hovered) {
            held |= 1 << On.HOVER.ordinal();
            if (effectPressed()) {
                held |= 1 << On.PRESS.ordinal();
            }
        }
        if (keyboardOn()) {
            held |= 1 << On.FOCUS.ordinal();
        }
        if (effectSelected()) {
            held |= 1 << On.SELECTED.ordinal();
        }
        if (!this.active) {
            held |= 1 << On.DISABLED.ordinal();
        }
        return held;
    }

    /**
     * Incubating. Runs {@code effects} while this widget is in state {@code on}, in place of what it ran there; none
     * (or null) removes them. An effect never moves the layout box: the face is drawn off it, by at most
     * {@link #bleed()}, and the family may turn an effect into its own ({@link FrameStyle#effectFor}).
     */
    @Incubating
    public BaseComponent effect(On on, Effect... effects) {
        if (effects == null || effects.length == 0) {
            if (this.effectSet != null) {
                this.effectSet.set(on, new Effect[0]);
            }
        } else {
            if (this.effectSet == null) {
                this.effectSet = new EffectSet();
            }
            this.effectSet.set(on, effects);
        }
        if (this.effectSet != null && this.effectSet.empty()) {
            this.effectSet = null;
        } else if (on == On.APPEAR && this.effectSet != null && this.effectSet.has(On.APPEAR) && this.visible) {
            this.effectSet.start(true);
        }
        return this;
    }

    /**
     * Incubating. Runs {@code effects} once, now, whatever state the widget is in: the custom trigger, as
     * {@code row.fire(Effects.pulse(3))} or {@code field.fire(Effects.shake(2))}. Fired again, it starts over.
     */
    @Incubating
    public void fire(Effect... effects) {
        if (effects == null || effects.length == 0) {
            return;
        }
        if (this.effectSet == null) {
            this.effectSet = new EffectSet();
        }
        this.effectSet.fire(effects, Redraw.quietClock());
        Redraw.ask();
    }

    /** Incubating. The pixels this widget's declared effects may draw outside its box, per side. */
    @Incubating
    public Insets bleed() {
        return this.effectSet == null ? Insets.NONE : this.effectSet.bleed();
    }

    /** {@link #bleed()}'s top, without building it: a clipping container reads it each frame. */
    int bleedTop() {
        return this.effectSet == null ? 0 : this.effectSet.bleedTop();
    }

    /** {@link #bleed()}'s bottom, without building it. */
    int bleedBottom() {
        return this.effectSet == null ? 0 : this.effectSet.bleedBottom();
    }

    int bleedLeft() {
        return this.effectSet == null ? 0 : this.effectSet.bleed().left();
    }

    int bleedRight() {
        return this.effectSet == null ? 0 : this.effectSet.bleed().right();
    }

    /** True while an effect drew past the box at the last frame. */
    boolean bleedShowing() {
        return liftNow() > 0 || this.effectSet != null && this.effectSet.outward() > 0;
    }

    /**
     * Inside a container's {@link Draw#clipChildren}, reopens its clip grown by this widget's bleed on each side where
     * the box lies inside it, while an effect shows or the pointer is over the box. True when it did.
     */
    private boolean widenClip(Draw d, int mx, int my) {
        if (!bleedShowing() && !(mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h)) {
            return false;
        }
        int top = bleedTop();
        int bottom = bleedBottom();
        int left = bleedLeft();
        int right = bleedRight();
        if ((top | bottom | left | right) == 0) {
            return false;
        }
        int x0 = d.childClip(0);
        int y0 = d.childClip(1);
        int x1 = d.childClip(2);
        int y1 = d.childClip(3);
        int nx0 = x0;
        int ny0 = y0;
        int nx1 = x1;
        int ny1 = y1;
        int from = bleedFromY();
        int to = bleedToY();
        if (from >= y0) {
            ny0 = Math.min(y0, from - top);
        }
        if (to <= y1) {
            ny1 = Math.max(y1, to + bottom);
        }
        if (this.x >= x0) {
            nx0 = Math.min(x0, this.x - left);
        }
        if (this.x + this.w <= x1) {
            nx1 = Math.max(x1, this.x + this.w + right);
        }
        if (nx0 == x0 && ny0 == y0 && nx1 == x1 && ny1 == y1) {
            return false;
        }
        d.endScissor();
        d.scissor(nx0, ny0, nx1, ny1);
        return true;
    }

    /** The top of the part whose effects draw past it, for a clipping container: the box, or a grid's lifted cell. */
    int bleedFromY() {
        return this.y;
    }

    /** {@link #bleedFromY}'s bottom. */
    int bleedToY() {
        return this.y + this.h;
    }

    /** Whole pixels the face was lifted at its last draw, 0 when it rests. */
    int liftNow() {
        return this.effectSet == null ? 0 : this.effectSet.lift;
    }

    /** Incubating. True while a press is held on this widget; {@link On#PRESS} counts it only under the pointer. */
    @Incubating
    protected boolean effectPressed() {
        return false;
    }

    /** Incubating. True while this widget is the chosen one, for {@link On#SELECTED}. */
    @Incubating
    protected boolean effectSelected() {
        return false;
    }

    /**
     * Incubating. How far its effects draw the face off its box now, in whole pixels: the pointer a child is asked
     * with moves by the same amount.
     */
    @Incubating
    protected final int faceDx() {
        return this.effectSet == null ? 0 : this.effectSet.shakeDx;
    }

    /** Incubating. {@link #faceDx} downward: a lift is negative. */
    @Incubating
    protected final int faceDy() {
        return this.effectSet == null ? 0 : -this.effectSet.lift;
    }

    private Box frameBox;

    /**
     * Incubating. The box to draw this widget's own frame in (its panel, plate, ring): the box grown on each side by
     * {@link Effects#grow} now, else the box itself. Content keeps its place and size. A widget that draws its frame
     * here takes the grow; one that does not is left as it is.
     */
    @Incubating
    protected final Box effectFrameBox() {
        int g = this.effectSet == null ? 0 : this.effectSet.grow;
        Box b = this.frameBox;
        if (b == null || b.x() != this.x - g || b.y() != this.y - g || b.w() != this.w + 2 * g || b.h() != this.h + 2 * g) {
            b = new Box(getClass().getSimpleName(), this.x - g, this.y - g, this.w + 2 * g, this.h + 2 * g);
            this.frameBox = b;
        }
        return b;
    }

    /**
     * Incubating. True for a widget that draws its tint itself, under its content, by {@link #drawTint}; otherwise the
     * tint is drawn over the widget.
     */
    @Incubating
    protected boolean drawsTintItself() {
        return false;
    }

    /** Incubating. The tint its effects show now, in the family's plate shape 1 px inside the box; nothing when none. */
    @Incubating
    protected final void drawTint(Draw d, Theme theme, int x, int y, int w, int h) {
        if (this.effectSet != null && this.effectSet.tint > 0F) {
            Palette p = theme.palette();
            theme.frame().plate(d, p, x + 1, y + 1, w - 2, h - 2, RowLook.tint(p, this.effectSet.tint), 0);
        }
    }

    /** The style this widget moves with now. */
    protected MotionStyle motion() {
        return MotionStyle.resolve(reducedMotion(), playerMotion(), this.motionStyle, screenMotion());
    }

    protected abstract void render(Draw d, Theme theme, int mx, int my, boolean hovered);

    /**
     * Called on a panel's open overlay before each draw, with the box it may cover (the panel's
     * {@link PanelComponent#overlayArea}): a list placed under its opener moves above it, or back in, here.
     */
    protected void placeOverlay(Theme theme, Box area) {
    }

    /** The widget this open overlay belongs to, whose own click only closes it; null when none. */
    BaseComponent overlayOpener() {
        return null;
    }

    /** The panel's translations, given when the panel adds this widget; a widget with default texts keeps them. */
    void words(Words words) {
    }

    /**
     * The container holding this widget sized it to {@code h}. A widget that keeps a declared height of its own (a
     * scroll box, a list) takes {@code h} as its new declared height, so its next fit does not undo the container's.
     */
    void heightGiven(int h) {
        this.h = h;
    }

    /** The container holding this widget sized it to {@code w}. A widget whose height follows its width refits. */
    void widthGiven(int w) {
        this.w = w;
    }

    /**
     * A default text: {@code own} when the mod set one, else the lang entry {@code key}, else {@code english}
     * when no panel gave words or the lang file lacks the key (the bench).
     */
    static String text(String own, Words words, String key, String english) {
        if (own != null) {
            return own;
        }
        if (words != null) {
            String found = words.get(key);
            if (!found.equals(key)) {
                return found;
            }
        }
        return english;
    }

    /** {@code count} names from {@code prefix.1} on; a key the lang file lacks keeps the English name. */
    static String[] names(Words words, String prefix, String[] english) {
        String[] out = english.clone();
        if (words != null) {
            for (int i = 0; i < out.length; i++) {
                String key = prefix + "." + (i + 1);
                String found = words.get(key);
                if (found != null && !found.equals(key)) {
                    out[i] = found;
                }
            }
        }
        return out;
    }

    /** Once per game tick, from the panel holding it; a widget holding others passes it on. */
    public void tick() {
    }

    /**
     * The screen holding this widget closed ({@link PanelComponent#closingAll}): free what outlives a draw, a baked
     * texture for instance. A widget holding others passes it on. Does nothing by default.
     */
    @Incubating
    protected void panelClosed() {
    }

    public boolean mouseClicked(double mx, double my, int button) {
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        return false;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        return false;
    }

    /** True for a widget that takes the keyboard when clicked. */
    protected boolean takesFocus() {
        return false;
    }

    /**
     * True, the default: an Escape this widget leaves unused while it holds the keyboard lets go of it and goes on
     * to the panel's back or the host's close at once, so a click on a list or a window never costs a second
     * Escape. A widget with something of its own to close (an open list, a text being edited) uses the key in
     * {@link #keyPressed} instead. False keeps the first Escape for letting go only.
     */
    protected boolean passesKeys() {
        return true;
    }

    /**
     * True while this widget, once focused, wants the raw key or mouse button rather than the kit's
     * {@link InputKey}: a key binding field waiting for its key.
     */
    protected boolean capturesKeys() {
        return false;
    }

    /** A raw key or mouse button while this widget {@link #capturesKeys}; true when it used it. */
    public boolean keyCaptured(KeyPress key) {
        return false;
    }

    /** A raw key let go while this widget {@link #capturesKeys}; true when it used it. */
    public boolean keyReleasedCaptured(KeyPress key) {
        return false;
    }

    /**
     * True for a widget Tab and the arrows stop on (see {@link PanelComponent#keyPressed}). A widget that
     * takes the keyboard is one; a control that reacts to Enter overrides this.
     */
    protected boolean navigable() {
        return takesFocus();
    }

    /**
     * The places the keyboard stops on in this widget, in reading order. A widget holding others,
     * from any package, overrides this to list its children so Tab and the arrows reach them.
     */
    public List<BaseComponent> stops() {
        return navigable() ? List.of(this) : List.of();
    }

    /**
     * The wells this widget draws over menu slots, screen coordinates; empty for a widget that holds no menu
     * slot. A container screen places a menu slot on the first well that holds its item. A slot part of your
     * own overrides this; the built-in ones list their cells while they hold the menu ({@code holdsMenu}).
     */
    @Incubating
    protected List<SlotLayout.Well> menuWells() {
        return List.of();
    }

    /** The keyboard arrives on this stop, forward by Tab or back by Shift+Tab. */
    protected void enter(boolean forward) {
    }

    /**
     * The keyboard arrives on this stop by an arrow ({@code key}) that left the previous stop, whose focus
     * box was {@code from}. A stop with several cells starts on the cell beside {@code from}.
     */
    @Incubating
    protected void enterFrom(InputKey key, Box from) {
        enter(key == InputKey.DOWN || key == InputKey.RIGHT);
    }

    /** Enter or Space while the keyboard is on this stop; true when it did something. */
    protected boolean activate() {
        return false;
    }

    /** The box the focus ring goes around, screen coordinates; it follows the face its effects move. */
    protected Box focusBox() {
        if (this.effectSet == null || this.effectSet.lift == 0) {
            return box();
        }
        return new Box(getClass().getSimpleName(), this.x, this.y - this.effectSet.lift, this.w, this.h);
    }

    /** {@link #focusBox} in this family, for a widget whose outline the family draws past its box. */
    protected Box focusBox(FrameStyle frame) {
        return focusBox();
    }

    /**
     * Marks this widget as the keyboard's stop its own way, over its last draw; false leaves the panel
     * to ring it.
     */
    protected boolean drawFocus(Draw d, Theme theme) {
        return false;
    }

    /** The corner radius of {@link #focusBox}, which the ring follows. */
    protected int focusCorner() {
        return 3;
    }

    /** {@link #focusCorner} in this family, for a widget whose corners the family draws: the ring is that corner grown. */
    protected int focusCorner(FrameStyle frame) {
        return focusCorner();
    }

    /**
     * True while this widget holds the keyboard ({@link #focused}) or the panel's keyboard cursor stands on it. A stop
     * that does not take the keyboard ({@link #takesFocus} false) still gets the keys and typed characters while the
     * cursor is on it, and reads this, not {@code focused}, for those keys and for its keyboard look.
     */
    @Incubating
    protected final boolean keyboardOn() {
        return this.focused || this.cursorOn;
    }

    /** A key while this widget is {@link #focused}, or while the keyboard is on this stop; true when it used it. */
    public boolean keyPressed(InputKey key, boolean shift) {
        return false;
    }

    /** A typed character, as a code point, while this widget is {@link #focused}, or while the keyboard is on this stop. */
    public boolean charTyped(int codepoint) {
        return false;
    }

    public static void click() {
        sound().click();
    }
}
