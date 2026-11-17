package dev.dryaides.minuit.internal;

import dev.dryaides.minuit.ButtonComponent;
import dev.dryaides.minuit.CheckboxComponent;
import dev.dryaides.minuit.Draw;
import dev.dryaides.minuit.Effect;
import dev.dryaides.minuit.FrameStyle;
import dev.dryaides.minuit.Heading;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Palette;
import dev.dryaides.minuit.Shapes;

/**
 * A frame style that hands every call to another, for a wrapper that changes a few parts and leaves the rest as the
 * family drew them, defaults and metrics included. Not API.
 */
public abstract class DelegatingFrameStyle implements FrameStyle {
    protected final FrameStyle base;

    protected DelegatingFrameStyle(FrameStyle base) {
        this.base = base;
    }

    @Override
    public Insets bleed() {
        return this.base.bleed();
    }

    @Override
    public int corner() {
        return this.base.corner();
    }

    @Override
    public void shadow(Draw d, Palette p, int x, int y, int w, int h, int color) {
        this.base.shadow(d, p, x, y, w, h, color);
    }

    @Override
    public void dropShadow(Draw d, Palette p, int x, int y, int w, int h, int depth) {
        this.base.dropShadow(d, p, x, y, w, h, depth);
    }

    @Override
    public Effect effectFor(Effect asked) {
        return this.base.effectFor(asked);
    }

    @Override
    public Insets panelInsets() {
        return this.base.panelInsets();
    }

    @Override
    public int panelShadow() {
        return this.base.panelShadow();
    }

    @Override
    public void panel(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.panel(d, p, x, y, w, h);
    }

    @Override
    public void header(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.header(d, p, x, y, w, h);
    }

    @Override
    public void section(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.section(d, p, x, y, w, h);
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        this.base.well(d, p, x, y, w, h, focused);
    }

    @Override
    public void well(Draw d, Palette p, int x, int y, int w, int h, boolean focused, boolean lit) {
        this.base.well(d, p, x, y, w, h, focused, lit);
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, boolean highlight) {
        this.base.raised(d, p, x, y, w, h, color, highlight);
    }

    @Override
    public void raised(Draw d, Palette p, int x, int y, int w, int h, int color, Shapes.Relief relief) {
        this.base.raised(d, p, x, y, w, h, color, relief);
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color, Shapes.Relief relief) {
        this.base.button(d, p, x, y, w, h, role, color, relief);
    }

    @Override
    public int selectedFace(Palette p, float hover) {
        return this.base.selectedFace(p, hover);
    }

    @Override
    public Shapes.Relief selectedRelief() {
        return this.base.selectedRelief();
    }

    @Override
    public void iconFrame(Draw d, Palette p, int x, int y, int size) {
        this.base.iconFrame(d, p, x, y, size);
    }

    @Override
    public int iconFrameInk(Palette p) {
        return this.base.iconFrameInk(p);
    }

    @Override
    public FrameStyle iconStyle() {
        return this.base.iconStyle();
    }

    @Override
    public int pressTravel() {
        return this.base.pressTravel();
    }

    @Override
    public int pressMs() {
        return this.base.pressMs();
    }

    @Override
    public void button(Draw d, Palette p, int x, int y, int w, int h, ButtonComponent.Role role, int color, Shapes.Relief relief, int sunk) {
        this.base.button(d, p, x, y, w, h, role, color, relief, sunk);
    }

    @Override
    public int buttonLip(int h) {
        return this.base.buttonLip(h);
    }

    @Override
    public int pressShiftX() {
        return this.base.pressShiftX();
    }

    @Override
    public int selectedTravel() {
        return this.base.selectedTravel();
    }

    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color) {
        this.base.bar(d, p, x, y, w, h, value, color);
    }

    @Override
    public void knob(Draw d, Palette p, int x, int y, boolean lit) {
        this.base.knob(d, p, x, y, lit);
    }

    @Override
    public void track(Draw d, Palette p, int x, int y, int w, int h, int color) {
        this.base.track(d, p, x, y, w, h, color);
    }

    @Override
    public void trackEdge(Draw d, Palette p, int x, int y, int w, int h, int color) {
        this.base.trackEdge(d, p, x, y, w, h, color);
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active) {
        this.base.toggleKnob(d, p, x, y, face, active);
    }

    @Override
    public void groove(Draw d, Palette p, int x, int y, int w, int h, int filled, int steps, boolean active) {
        this.base.groove(d, p, x, y, w, h, filled, steps, active);
    }

    @Override
    public void toggleKnob(Draw d, Palette p, int x, int y, int face, boolean active, boolean lit) {
        this.base.toggleKnob(d, p, x, y, face, active, lit);
    }

    @Override
    public void slot(Draw d, Palette p, int x, int y, boolean hovered, boolean marked) {
        this.base.slot(d, p, x, y, hovered, marked);
    }

    @Override
    public void field(Draw d, Palette p, int x, int y, int w, int h, boolean focused) {
        this.base.field(d, p, x, y, w, h, focused);
    }

    @Override
    public int fieldText(Palette p) {
        return this.base.fieldText(p);
    }

    @Override
    public int fieldHint(Palette p) {
        return this.base.fieldHint(p);
    }

    @Override
    public void hotbar(Draw d, Palette p, int x, int y) {
        this.base.hotbar(d, p, x, y);
    }

    @Override
    public void hotbarSelection(Draw d, Palette p, int x, int y) {
        this.base.hotbarSelection(d, p, x, y);
    }

    @Override
    public boolean gameWidgets() {
        return this.base.gameWidgets();
    }

    @Override
    public boolean selectedKeepsRelief() {
        return this.base.selectedKeepsRelief();
    }

    @Override
    public void chosenSegment(Draw d, Palette p, int x, int y, int w, int h, int face) {
        this.base.chosenSegment(d, p, x, y, w, h, face);
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        this.base.checkbox(d, p, x, y, side, on, lit, active);
    }

    @Override
    public void sliderBar(Draw d, Palette p, int x, int y, int w, int h, boolean lit, boolean active) {
        this.base.sliderBar(d, p, x, y, w, h, lit, active);
    }

    @Override
    public void sliderHandle(Draw d, Palette p, int x, int y, int h, boolean lit) {
        this.base.sliderHandle(d, p, x, y, h, lit);
    }

    @Override
    public void tab(Draw d, Palette p, int x, int y, int w, int h, boolean selected, boolean lit) {
        this.base.tab(d, p, x, y, w, h, selected, lit);
    }

    @Override
    public int buttonHeight() {
        return this.base.buttonHeight();
    }

    @Override
    public int tabHeight(int base) {
        return this.base.tabHeight(base);
    }

    @Override
    public int tabInset(int h, boolean selected) {
        return this.base.tabInset(h, selected);
    }

    @Override
    public void tabRule(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.tabRule(d, p, x, y, w, h);
    }

    @Override
    public int tabGap() {
        return this.base.tabGap();
    }

    @Override
    public int tabText(Palette p, boolean selected, boolean active) {
        return this.base.tabText(p, selected, active);
    }

    @Override
    public int scrollerGap() {
        return this.base.scrollerGap();
    }

    @Override
    public void scroller(Draw d, Palette p, int x, int y, int h, int thumbY, int thumbH, boolean lit) {
        this.base.scroller(d, p, x, y, h, thumbY, thumbH, lit);
    }

    @Override
    public void plate(Draw d, Palette p, int x, int y, int w, int h, int fill, int edge) {
        this.base.plate(d, p, x, y, w, h, fill, edge);
    }

    @Override
    public void ringAround(Draw d, Palette p, int x, int y, int w, int h, int outset, int color) {
        this.base.ringAround(d, p, x, y, w, h, outset, color);
    }

    @Override
    public int buttonCorner() {
        return this.base.buttonCorner();
    }

    @Override
    public void panelEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        this.base.panelEdge(d, p, x, y, w, h, thickness, color);
    }

    @Override
    public void plateEdge(Draw d, Palette p, int x, int y, int w, int h, int thickness, int color) {
        this.base.plateEdge(d, p, x, y, w, h, thickness, color);
    }

    @Override
    public int plateCorner(int w, int h) {
        return this.base.plateCorner(w, h);
    }

    @Override
    public void dot(Draw d, Palette p, int x, int y, int side, int fill, int edge) {
        this.base.dot(d, p, x, y, side, fill, edge);
    }

    @Override
    public void row(Draw d, Palette p, int x, int y, int w, int h, int face) {
        this.base.row(d, p, x, y, w, h, face);
    }

    @Override
    public void disabledButton(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.disabledButton(d, p, x, y, w, h);
    }

    @Override
    public void popup(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.popup(d, p, x, y, w, h);
    }

    @Override
    public void checkbox(Draw d, Palette p, int x, int y, int side, CheckboxComponent.State state, boolean lit, boolean active) {
        this.base.checkbox(d, p, x, y, side, state, lit, active);
    }

    @Override
    public void radio(Draw d, Palette p, int x, int y, int side, boolean on, boolean lit, boolean active) {
        this.base.radio(d, p, x, y, side, on, lit, active);
    }

    @Override
    public void toast(Draw d, Palette p, int x, int y, int w, int h) {
        this.base.toast(d, p, x, y, w, h);
    }

    @Override
    public void selectedMark(Draw d, Palette p, int x, int y, int w, int h, int color) {
        this.base.selectedMark(d, p, x, y, w, h, color);
    }

    @Override
    public void bar(Draw d, Palette p, int x, int y, int w, int h, float value, int color, float trail, int trailColor) {
        this.base.bar(d, p, x, y, w, h, value, color, trail, trailColor);
    }

    @Override
    public void rarity(Draw d, Palette p, int x, int y, int w, int h, int pips, int color) {
        this.base.rarity(d, p, x, y, w, h, pips, color);
    }

    @Override
    public void tail(Draw d, Palette p, int tipX, int edgeY, int depth, boolean down) {
        this.base.tail(d, p, tipX, edgeY, depth, down);
    }

    @Override
    public String maskGlyph() {
        return this.base.maskGlyph();
    }

    @Override
    public int headingStyle(Heading level) {
        return this.base.headingStyle(level);
    }

    @Override
    public int headingInk(Palette p, Heading level) {
        return this.base.headingInk(p, level);
    }
}
