package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;

final class SurfaceBody extends PanelComponent {
    private int bodyW;
    private int bodyH;

    SurfaceBody(Theme theme, Words words) {
        super(theme, words, 0, 0);
    }

    void use(Theme current) {
        theme = current;
    }

    void showOverlay(BaseComponent widget) {
        overlay = widget;
    }

    void place(int x, int y, int w, int h) {
        left = x;
        top = y;
        bodyW = w;
        bodyH = h;
    }

    <W extends BaseComponent> W put(W widget) {
        return add(widget);
    }

    void clearWidgets() {
        focus(null);
        widgets.clear();
    }

    boolean atEnd(boolean backwards) {
        java.util.List<BaseComponent> all = stops();
        if (all.isEmpty()) {
            return true;
        }
        BaseComponent at = focus() != null ? focus() : cursor();
        return at == null ? false : all.get(backwards ? 0 : all.size() - 1) == at;
    }

    @Override public int width() { return bodyW; }
    @Override public int height() { return bodyH; }

    @Override
    protected void drawBackground(Draw d, int mx, int my) {
    }
}
