package dev.dryaides.minuit.widget;

import dev.dryaides.minuit.Box;
import dev.dryaides.minuit.Incubating;
import dev.dryaides.minuit.InputKey;
import dev.dryaides.minuit.Insets;
import dev.dryaides.minuit.Words;
import dev.dryaides.minuit.draw.Draw;
import dev.dryaides.minuit.theme.Theme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Children laid one under another: each keeps its own height and takes the stack's width, {@code gap} pixels
 * apart. The stack's height is the sum, so it can be the single {@link DrawerComponent#content} of a drawer
 * (a facts list over a progress bar), or sit in any panel in place of hand-placed y values.
 *
 * <pre>{@code
 * StackComponent stack = new StackComponent(new Box("stack", 0, 0, 180, 0)).gap(6);
 * stack.add(new DescriptionListComponent(new Box("facts", 0, 0, 0, 48)));
 * stack.add(new ProgressComponent(new Box("bar", 0, 0, 0, 10)));
 * drawer.content(stack);
 * }</pre>
 *
 * <p>The layout reruns on every {@link #add} and every frame, so a child that changes its height moves the ones
 * below it. The stack draws nothing of its own.
 *
 * <p>{@link #vertical vertical(false)} lays the children side by side instead: each keeps the width it had when
 * added and a child added with width 0 shares what the fixed widths and gaps leave over with the other width-0
 * children (a full-width button beside a fixed counter). The children take the box height, or keep their own
 * when the box height is 0, and the stack is then as tall as the tallest.
 *
 * <p>{@link #padding(int)} keeps room between the box edges and the children; {@link #align} places each child
 * across the stack (left to right in a column, top to bottom in a row) when it should keep its own size there:
 * <pre>{@code
 * StackComponent column = new StackComponent(new Box("menu", 0, 0, 160, 0)).padding(6).align(StackComponent.Align.CENTER);
 * }</pre>
 */
public class StackComponent extends BaseComponent {

    /** Where a child sits across the stack. */
    @Incubating
    public enum Align {
        /** Left in a column, top in a row. */
        START,
        CENTER,
        /** Right in a column, bottom in a row. */
        END,
        /** The child takes the full width of a column, or the box height of a row: the default. */
        STRETCH
    }

    private final List<BaseComponent> children = new ArrayList<>();
    private final Set<BaseComponent> fill = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<BaseComponent, Integer> own = new IdentityHashMap<>();
    private final Map<BaseComponent, Integer> ownH = new IdentityHashMap<>();
    private final int boxH;
    private int gap = 4;
    private boolean vertical = true;
    private Insets padding = Insets.NONE;
    private Align align = Align.STRETCH;
    private Words words;

    public StackComponent(Box box) {
        super(box);
        this.boxH = Math.max(0, box.h());
    }

    /** True by default: children one under another. False lays them side by side, see the class comment. */
    @Incubating
    public StackComponent vertical(boolean vertical) {
        this.vertical = vertical;
        layout();
        return this;
    }

    /** Pixels between two children, 4 by default. */
    public StackComponent gap(int gap) {
        this.gap = Math.max(0, gap);
        layout();
        return this;
    }

    /** Pixels kept free inside the box on every side, 0 by default. */
    @Incubating
    public StackComponent padding(int all) {
        return padding(all, all);
    }

    /** {@code horizontal} pixels kept free on the left and right, {@code vertical} on the top and bottom. */
    @Incubating
    public StackComponent padding(int horizontal, int vertical) {
        return padding(new Insets(vertical, horizontal, horizontal, vertical));
    }

    /** Pixels kept free inside the box per side; null for none. */
    @Incubating
    public StackComponent padding(Insets padding) {
        Insets in = padding == null ? Insets.NONE : padding;
        this.padding = new Insets(Math.max(0, in.top()), Math.max(0, in.left()), Math.max(0, in.right()),
                Math.max(0, in.bottom()));
        layout();
        return this;
    }

    @Incubating
    public Insets padding() {
        return this.padding;
    }

    /**
     * Where the children sit across the stack, {@link Align#STRETCH} by default. Other than stretch, a child keeps
     * the width (in a column) or height (in a row) it had when added; a child added with 0 there still stretches.
     */
    @Incubating
    public StackComponent align(Align align) {
        this.align = align == null ? Align.STRETCH : align;
        layout();
        return this;
    }

    @Incubating
    public Align align() {
        return this.align;
    }

    /**
     * Adds a child under the last (or beside it, see {@link #vertical}). Down, its x, y and width are set by the
     * stack and its height is its own. Across, a child of width 0 fills the leftover width.
     */
    public <W extends BaseComponent> W add(W child) {
        if (this.words != null) {
            child.words(this.words);
        }
        this.children.add(child);
        this.own.put(child, child.w);
        this.ownH.put(child, child.h);
        if (child.w == 0) {
            this.fill.add(child);
        }
        layout();
        return child;
    }

    public List<BaseComponent> children() {
        return List.copyOf(this.children);
    }

    @Override
    void words(Words words) {
        this.words = words;
        this.children.forEach(child -> child.words(words));
    }

    private void layout() {
        if (!this.vertical) {
            layoutAcross();
            return;
        }
        Insets pad = this.padding;
        int inner = Math.max(0, this.w - pad.left() - pad.right());
        int start = this.y + pad.top();
        int top = start;
        for (BaseComponent child : this.children) {
            if (!child.visible()) {
                continue;
            }
            int own = this.own.get(child);
            child.w = this.align == Align.STRETCH || own == 0 ? inner : Math.min(own, inner);
            child.x = this.x + pad.left() + offset(inner, child.w);
            child.y = top;
            top += child.h + this.gap;
        }
        int content = Math.max(0, top - start - (top > start ? this.gap : 0));
        this.h = content + pad.top() + pad.bottom();
    }

    private int offset(int room, int size) {
        return switch (this.align) {
            case CENTER -> (room - size) / 2;
            case END -> room - size;
            default -> 0;
        };
    }

    private void layoutAcross() {
        int shown = 0;
        int fixed = 0;
        int fills = 0;
        int tallest = 0;
        for (BaseComponent child : this.children) {
            if (!child.visible()) {
                continue;
            }
            shown++;
            tallest = Math.max(tallest, child.h);
            if (this.fill.contains(child)) {
                fills++;
            } else {
                child.w = this.own.get(child);
                fixed += child.w;
            }
        }
        Insets pad = this.padding;
        int leftover = Math.max(0, this.w - pad.left() - pad.right() - fixed - this.gap * Math.max(0, shown - 1));
        int share = fills == 0 ? 0 : leftover / fills;
        int extra = fills == 0 ? 0 : leftover % fills;
        int inner = this.boxH > 0 ? Math.max(0, this.boxH - pad.top() - pad.bottom()) : tallest;
        int left = this.x + pad.left();
        for (BaseComponent child : this.children) {
            if (!child.visible()) {
                continue;
            }
            child.x = left;
            if (this.fill.contains(child)) {
                child.w = share + (extra-- > 0 ? 1 : 0);
            }
            if (this.boxH > 0) {
                int own = this.ownH.get(child);
                child.heightGiven(this.align == Align.STRETCH || own == 0 ? inner : Math.min(own, inner));
            }
            child.y = this.y + pad.top() + (this.align == Align.STRETCH ? 0 : offset(inner, child.h));
            left += child.w + this.gap;
        }
        this.h = this.boxH > 0 ? this.boxH : tallest + pad.top() + pad.bottom();
    }

    @Override
    protected void render(Draw d, Theme theme, int mx, int my, boolean hovered) {
        layout();
        if (!this.focused()) {
            this.children.forEach(child -> child.focused(false));
        }
        for (BaseComponent child : this.children) {
            child.draw(d, theme, mx, my, this.delta);
        }
    }

    @Override
    public List<String> tooltipAt(double mx, double my) {
        BaseComponent child = tipChild(mx, my);
        return child != null ? child.tooltipAt(mx, my) : this.tooltipLines();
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
        BaseComponent child = tipChild(mx, my);
        return child != null ? child.tooltipBox(mx, my, room) : null;
    }

    private BaseComponent tipChild(double mx, double my) {
        for (int i = this.children.size() - 1; i >= 0; i--) {
            BaseComponent child = this.children.get(i);
            if (child.visible() && child.tooltipAt(mx, my) != null) {
                return child;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!this.visible() || !isOver(mx, my)) {
            return false;
        }
        for (BaseComponent child : this.children) {
            child.focused(this.focused() && child.visible() && child.active() && child.takesFocus() && child.isOver(mx, my));
        }
        for (BaseComponent child : List.copyOf(this.children)) {
            if (child.visible() && child.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean any = false;
        for (BaseComponent child : this.children) {
            any |= child.mouseReleased(mx, my, button);
        }
        return any;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        for (BaseComponent child : this.children) {
            if (child.visible() && child.mouseDragged(mx, my, button, dx, dy)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        for (BaseComponent child : this.children) {
            if (child.visible() && child.mouseScrolled(mx, my, amount)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<BaseComponent> stops() {
        List<BaseComponent> stops = new ArrayList<>();
        for (BaseComponent child : PanelComponent.readingOrder(this.children)) {
            if (child.visible() && child.active()) {
                stops.addAll(child.stops());
            }
        }
        return stops;
    }

    @Override
    protected boolean takesFocus() {
        return this.children.stream().anyMatch(BaseComponent::takesFocus);
    }

    @Override
    public boolean keyPressed(InputKey key, boolean shift) {
        for (BaseComponent child : this.children) {
            if (child.focused() && child.keyPressed(key, shift)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean charTyped(int codepoint) {
        for (BaseComponent child : this.children) {
            if (child.focused() && child.charTyped(codepoint)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        for (BaseComponent child : List.copyOf(this.children)) {
            child.tick();
        }
    }

    @Override
    protected void panelClosed() {
        for (BaseComponent child : List.copyOf(this.children)) {
            child.panelClosed();
        }
    }
}
