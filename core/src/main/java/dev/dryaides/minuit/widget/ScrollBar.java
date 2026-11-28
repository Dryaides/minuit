package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.FrameStyle;
import dev.dryaides.minuit.theme.Theme;
import dev.dryaides.minuit.internal.Maths;

public final class ScrollBar {
    static final int WIDTH = ScrollComponent.BAR;
    private static final int MIN_THUMB = 10;
    static final int WHEEL_ROWS = 1;

    public static int x(FrameStyle frame, int right) {
        return right - WIDTH + frame.scrollerGap();
    }

    static int room(FrameStyle frame) {
        return WIDTH + 1 - frame.scrollerGap();
    }

    static int wellX(FrameStyle frame, int x, int w) {
        return x(frame, x + w - 2);
    }

    static int wellRoom(FrameStyle frame) {
        return room(frame) + 1;
    }

    private int total;
    private int view;
    private int offset;
    private double grab = -1;
    private int grabOffset;
    private int grabTrack;

    void content(int total, int view) {
        this.total = Math.max(0, total);
        this.view = Math.max(0, view);
        offset(this.offset);
    }

    int offset() {
        return this.offset;
    }

    void offset(int value) {
        this.offset = Maths.clamp(value, 0, max());
    }

    int max() {
        return Math.max(0, this.total - this.view);
    }

    boolean wheel(double amount, int step) {
        int before = this.offset;
        offset(this.offset - (int) Math.round(amount * step));
        return this.offset != before;
    }

    int thumbLength(int h) {
        return Math.min(h, Math.max(MIN_THUMB, h * this.view / Math.max(1, this.total)));
    }

    int thumbTop(int y, int h) {
        int max = max();
        return y + (max == 0 ? 0 : (h - thumbLength(h)) * this.offset / max);
    }

    boolean overThumb(double mx, double my, int x, int y, int h) {
        int top = thumbTop(y, h);
        return mx >= x && mx < x + WIDTH && my >= top && my < top + thumbLength(h);
    }

    boolean press(double mx, double my, int x, int y, int h) {
        if (max() == 0 || mx < x || mx >= x + WIDTH) {
            return false;
        }
        int top = thumbTop(y, h);
        if (my < top || my >= top + thumbLength(h)) {
            offset(this.offset + (my < top ? -this.view : this.view));
        }
        this.grab = my;
        this.grabOffset = this.offset;
        this.grabTrack = h;
        return true;
    }

    boolean drag(double my) {
        if (this.grab < 0) {
            return false;
        }
        int travel = this.grabTrack - thumbLength(this.grabTrack);
        if (travel > 0) {
            offset(this.grabOffset + (int) Math.round((my - this.grab) * max() / travel));
        }
        return true;
    }

    void release() {
        this.grab = -1;
    }

    boolean dragging() {
        return this.grab >= 0;
    }

    void draw(Draw d, Theme t, int x, int y, int h, boolean lit) {
        if (max() > 0) {
            t.frame().scroller(d, t.palette(), x, y, h, thumbTop(y, h), thumbLength(h), lit || dragging());
        }
    }
}
