package dev.dryaides.minuit;

import java.util.ArrayList;
import java.util.List;

/**
 * Several widgets side by side as one, each keeping its own size, a gap apart and centred on the row's height;
 * the row is as wide as they are. Draws them and hands them the mouse, the tips and the ticks. Hidden ones take
 * no room.
 */
final class WidgetRow extends BaseComponent {

    static final int GAP = 2;

    private final List<BaseComponent> widgets;

    WidgetRow(List<BaseComponent> widgets) {
        super(0, 0, 0, 0);
        this.widgets = new ArrayList<>(widgets);
        layout();
    }

    List<BaseComponent> widgets() {
        return this.widgets;
    }

    /** Places the widgets from {@link #x} and {@link #y} and sets this row's width and height to theirs. */
    void layout() {
        int height = 0;
        for (BaseComponent widget : this.widgets) {
            if (widget.visible) {
                height = Math.max(height, widget.h);
            }
        }
        int at = this.x;
        for (BaseComponent widget : this.widgets) {
            if (!widget.visible) {
                continue;
            }
            widget.x = at;
            widget.y = this.y + (height - widget.h) / 2;
            at += widget.w + GAP;
        }
        this.w = Math.max(0, at - this.x - GAP);
        this.h = height;
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        layout();
        for (BaseComponent widget : this.widgets) {
            widget.draw(d, theme, mx, my, this.delta);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        layout();
        for (BaseComponent widget : this.widgets) {
            if (widget.visible && widget.isOver(mx, my) && widget.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean used = false;
        for (BaseComponent widget : this.widgets) {
            used |= widget.mouseReleased(mx, my, button);
        }
        return used;
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        BaseComponent widget = under(mx, my);
        return widget != null ? widget.tooltipAt(mx, my) : null;
    }

    @Override
    public Box tooltipAvoids(double mx, double my) {
        return tipBox(mx, my, false);
    }

    @Override
    public Box tooltipRoom(double mx, double my) {
        return tipBox(mx, my, true);
    }

    private Box tipBox(double mx, double my, boolean room) {
        BaseComponent widget = under(mx, my);
        return widget != null ? widget.tooltipBox(mx, my, room) : null;
    }

    private BaseComponent under(double mx, double my) {
        for (BaseComponent widget : this.widgets) {
            if (widget.visible && widget.isOver(mx, my)) {
                return widget;
            }
        }
        return null;
    }

    @Override
    public Tip tipAt(double mx, double my) {
        for (BaseComponent widget : this.widgets) {
            if (widget.visible && widget.isOver(mx, my)) {
                return widget.tipAt(mx, my);
            }
        }
        return null;
    }

    @Override
    public List<BaseComponent> stops() {
        layout();
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent widget : this.widgets) {
            if (widget.visible && widget.active) {
                stops.addAll(widget.stops());
            }
        }
        return stops;
    }

    @Override
    public void tick() {
        for (BaseComponent widget : this.widgets) {
            widget.tick();
        }
    }
}
