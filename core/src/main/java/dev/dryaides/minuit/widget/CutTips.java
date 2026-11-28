package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.internal.LayoutFindings;

import java.util.Arrays;

public final class CutTips {
    private float baseX;
    private float baseY;
    private float baseScale = 1F;
    private int count;
    private float[] rects = new float[64];
    private String[] fulls = new String[16];
    private String[] shown = new String[16];
    private BaseComponent[] widgets = new BaseComponent[16];
    private BaseComponent[] components = new BaseComponent[16];
    private boolean[] overlays = new boolean[16];
    BaseComponent widget;
    boolean overlay;
    private String[] scrolled = new String[4];
    private int scrolledCount;
    private double pointerX = Double.NaN;
    private double pointerY = Double.NaN;

    void pointer(double mx, double my) {
        this.pointerX = mx;
        this.pointerY = my;
    }

    public void scrolled(String full) {
        if (this.scrolledCount == this.scrolled.length) {
            this.scrolled = Arrays.copyOf(this.scrolled, this.scrolledCount * 2);
        }
        this.scrolled[this.scrolledCount++] = full;
    }

    boolean repeatsScrolled(String line) {
        for (int i = 0; i < this.scrolledCount; i++) {
            if (line.endsWith(this.scrolled[i])) {
                return true;
            }
        }
        return false;
    }

    boolean anyScrolled() {
        return this.scrolledCount > 0;
    }

    public boolean pointerOver(Draw d, int x, int y, int width) {
        float k = d.atScale() / this.baseScale;
        double left = (d.atX() - this.baseX) / this.baseScale + k * x;
        double top = (d.atY() - this.baseY) / this.baseScale + k * y;
        if (!(this.pointerX >= left) || this.pointerY < top || this.pointerX >= left + k * width
                || this.pointerY >= top + k * 9) {
            return false;
        }
        return this.widget == null || this.widget.visible() && this.widget.box().contains(this.pointerX, this.pointerY);
    }

    void begin(Draw d) {
        this.baseX = d.atX();
        this.baseY = d.atY();
        this.baseScale = d.atScale();
        Arrays.fill(this.widgets, 0, this.count, null);
        Arrays.fill(this.components, 0, this.count, null);
        LayoutFindings.begin();
        this.count = 0;
        Arrays.fill(this.scrolled, 0, this.scrolledCount, null);
        this.scrolledCount = 0;
        this.widget = null;
        this.overlay = false;
    }

    public void add(Draw d, int x, int y, int width, String cut, String full) {
        if (this.count == this.fulls.length) {
            int n = this.count * 2;
            this.rects = Arrays.copyOf(this.rects, n * 4);
            this.fulls = Arrays.copyOf(this.fulls, n);
            this.shown = Arrays.copyOf(this.shown, n);
            this.widgets = Arrays.copyOf(this.widgets, n);
            this.components = Arrays.copyOf(this.components, n);
            this.overlays = Arrays.copyOf(this.overlays, n);
        }
        float k = d.atScale() / this.baseScale;
        int at = this.count * 4;
        this.rects[at] = (d.atX() - this.baseX) / this.baseScale + k * x;
        this.rects[at + 1] = (d.atY() - this.baseY) / this.baseScale + k * y;
        this.rects[at + 2] = k * width;
        this.rects[at + 3] = k * 9;
        this.fulls[this.count] = full;
        this.shown[this.count] = cut;
        this.widgets[this.count] = this.widget;
        this.components[this.count] = d.cutComponent;
        this.overlays[this.count] = this.overlay;
        this.count++;
        LayoutFindings.cut(d.cutComponent, true, this.rects[at], this.rects[at + 1], this.rects[at + 2],
                this.rects[at + 3], cut, full);
    }

    public void note(Draw d, int x, int y, int width, String cut, String full) {
        float k = d.atScale() / this.baseScale;
        LayoutFindings.cut(d.cutComponent, true, (d.atX() - this.baseX) / this.baseScale + k * x,
                (d.atY() - this.baseY) / this.baseScale + k * y, k * width, k * 9, cut, full);
    }

    public static void loose(Draw d, int x, int y, int width, String cut, String full) {
        LayoutFindings.cut(d.cutComponent, false, d.atX() + d.atScale() * x, d.atY() + d.atScale() * y,
                d.atScale() * width, d.atScale() * 9, cut, full);
    }

    int at(double mx, double my, boolean overlayOnly) {
        for (int i = this.count - 1; i >= 0; i--) {
            if (overlayOnly && !this.overlays[i]) {
                continue;
            }
            int at = i * 4;
            if (mx < this.rects[at] || my < this.rects[at + 1] || mx >= this.rects[at] + this.rects[at + 2]
                    || my >= this.rects[at + 1] + this.rects[at + 3]) {
                continue;
            }
            BaseComponent w = this.widgets[i];
            if (w != null && (!w.visible() || !w.box().contains(mx, my))) {
                continue;
            }
            return i;
        }
        return -1;
    }

    int size() {
        return this.count;
    }

    String full(int i) {
        return this.fulls[i];
    }

    String shown(int i) {
        return this.shown[i];
    }

    float rect(int i, int part) {
        return this.rects[i * 4 + part];
    }

    BaseComponent component(int i) {
        return this.components[i];
    }
}
